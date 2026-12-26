package com.hdplayer.core.player

import androidx.media3.exoplayer.DefaultLoadControl
import kotlinx.coroutines.flow.first
import com.hdplayer.core.preferences.PreferencesRepository
import androidx.media3.exoplayer.video.VideoRendererEventListener
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.Renderer
import android.os.Handler
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.mkv.MatroskaExtractor
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.hdplayer.core.database.VaultDao
import com.hdplayer.core.database.VaultEntryEntity
import com.hdplayer.core.security.VaultDataSource
import com.hdplayer.core.security.VaultSessionGate
import com.hdplayer.core.security.VaultStorageManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

/**
 * Single source of truth for video foreground, background audio-only playback,
 * notification controls, audio focus, becoming noisy, and Bluetooth/headset media keys.
 */
@AndroidEntryPoint
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    @Inject lateinit var equalizerController: EqualizerController
    @Inject lateinit var vaultStorage: VaultStorageManager
    @Inject lateinit var vaultDao: VaultDao
    @Inject lateinit var preferencesRepository: PreferencesRepository

    private var mediaSession: MediaSession? = null
    private var player: ExoPlayer? = null

    override fun onCreate() {
        super.onCreate()
        val vaultFactory = VaultDataSource.Factory(vaultStorage) { entryId ->
            runBlocking { vaultDao.getById(entryId) }
        }
        val baseFactory = DefaultDataSource.Factory(this)
        val routingFactory = androidx.media3.datasource.DataSource.Factory {
            RoutingDataSource(baseFactory.createDataSource(), vaultFactory.createDataSource())
        }

        val baseExtractors = DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
            .setMatroskaExtractorFlags(0)
        // Wrap MatroskaExtractor so chained SeekHead -> SeekHead -> Cues MKVs become fully seekable!
        val extractorsFactory = ExtractorsFactory {
            baseExtractors.createExtractors().map { ext ->
                when (ext) {
                    is MatroskaExtractor -> ChainedSeekMatroskaExtractor(ext)
                    // Media3's AVI reader drops mu-law/A-law audio and DivX-3/H.263 video; use our forked copy.
                    is androidx.media3.extractor.avi.AviExtractor -> com.hdplayer.core.player.avi.AviExtractor()
                    else -> ext
                }
            }.toTypedArray()
        }

        val delayProcessor = AudioDelayProcessor()
        audioDelayProcessor = delayProcessor
        val renderersFactory = object : NextRenderersFactory(this@PlaybackService) {
            override fun buildVideoRenderers(
                context: Context,
                extensionRendererMode: Int,
                mediaCodecSelector: MediaCodecSelector,
                enableDecoderFallback: Boolean,
                eventHandler: Handler,
                eventListener: VideoRendererEventListener,
                allowedVideoJoiningTimeMs: Long,
                out: ArrayList<Renderer>,
            ) {
                super.buildVideoRenderers(
                    context, extensionRendererMode, mediaCodecSelector, enableDecoderFallback,
                    eventHandler, eventListener, allowedVideoJoiningTimeMs, out,
                )
                // Last resort for Motion-JPEG (old camera AVI) which has no hardware/FFmpeg decoder.
                out.add(MjpegVideoRenderer())
            }

            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink = DefaultAudioSink.Builder(context)
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .setAudioProcessors(arrayOf(delayProcessor))
                .build()
        }

        // Hardware decoders first; FFmpeg software decoders only when the device lacks a codec.
        val decoderMode = runCatching { runBlocking { preferencesRepository.preferences.first().decoderMode } }.getOrDefault("AUTO")
        renderersFactory.setExtensionRendererMode(
            when (decoderMode) {
                "HARDWARE" -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
                "SOFTWARE" -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
                else -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
            }
        )

        // If the preferred decoder fails to start (codec limit / unsupported profile), fall back to the next one
        // (e.g. FFmpeg) instead of failing playback.
        renderersFactory.setEnableDecoderFallback(true)

        // Low-latency buffering tuned for local files: start after ~0.4 s of media, keep 15 s of back buffer so
        // short backward seeks (-10 s button) are instant, and cap the forward buffer to stay light on memory.
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 40_000,
                /* bufferForPlaybackMs = */ 400,
                /* bufferForPlaybackAfterRebufferMs = */ 2_000,
            )
            .setBackBuffer(/* backBufferDurationMs = */ 15_000, /* retainBackBufferFromKeyframe = */ true)
            .build()

        val exo = ExoPlayer.Builder(this, renderersFactory)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(DefaultMediaSourceFactory(routingFactory, extractorsFactory))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        exo.setSeekParameters(SeekParameters.CLOSEST_SYNC)
        // Prepare the next playlist item in advance (first ~5 s) so 'next' and auto-advance start instantly.
        exo.setPreloadConfiguration(ExoPlayer.PreloadConfiguration(5_000_000L))
        PlaybackDiagnostics.attachTo(exo)

        exo.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                equalizerController.attachToSession(audioSessionId)
            }
        })
        if (exo.audioSessionId != 0) {
            equalizerController.attachToSession(exo.audioSessionId)
        }

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val sessionActivity = launchIntent?.let {
            PendingIntent.getActivity(this, 0, it, pendingFlags)
        }

        val sessionBuilder = MediaSession.Builder(this, exo)
        if (sessionActivity != null) sessionBuilder.setSessionActivity(sessionActivity)
        mediaSession = sessionBuilder.build()
        player = exo
        activePlayer = exo
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = mediaSession?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0 || p.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        activePlayer = null
        audioDelayProcessor = null
        equalizerController.release()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        player = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        var activePlayer: ExoPlayer? = null
            internal set

        @Volatile
        var audioDelayProcessor: AudioDelayProcessor? = null
            internal set
    }
}

/** Routes `vault://` URIs to in-memory AES-256-GCM VaultDataSource and all others to DefaultDataSource. */
@OptIn(UnstableApi::class)
private class RoutingDataSource(
    private val defaultSource: androidx.media3.datasource.DataSource,
    private val vaultSource: androidx.media3.datasource.DataSource,
) : androidx.media3.datasource.DataSource {
    private var active: androidx.media3.datasource.DataSource? = null

    override fun addTransferListener(transferListener: androidx.media3.datasource.TransferListener) {
        defaultSource.addTransferListener(transferListener)
        vaultSource.addTransferListener(transferListener)
    }

    override fun open(dataSpec: androidx.media3.datasource.DataSpec): Long {
        val target = if (dataSpec.uri.scheme == "vault") {
            if (!VaultSessionGate.isUnlocked()) {
                throw SecurityException("Private Vault is locked.")
            }
            vaultSource
        } else {
            defaultSource
        }
        active = target
        return target.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        active?.read(buffer, offset, length) ?: C.RESULT_END_OF_INPUT

    override fun getUri(): Uri? = active?.uri

    override fun close() {
        active?.close()
        active = null
    }
}
