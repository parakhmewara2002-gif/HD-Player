package com.hdplayer.core.player

import android.os.Build
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import java.util.ArrayDeque
import java.util.Locale

/**
 * Clean-room in-memory playback diagnostic ring-buffer (100% offline, zero telemetry).
 * Captures decoder names, dropped frames, playback states, seek requests, discontinuities, and errors.
 */
@OptIn(UnstableApi::class)
object PlaybackDiagnostics {
    private const val MAX_EVENTS = 64

    private val lock = Any()
    private val events = ArrayDeque<String>(MAX_EVENTS)

    private fun monotonicMs(): Long =
        runCatching { SystemClock.elapsedRealtime() }.getOrElse { System.nanoTime() / 1_000_000L }

    @Volatile var sessionStartElapsedMs: Long = 0L
        private set
    @Volatile var videoDecoderName: String = "none"
        private set
    @Volatile var audioDecoderName: String = "none"
        private set
    @Volatile var droppedFrames: Long = 0L
        private set
    @Volatile var lastError: String = "none"
        private set
    @Volatile var seekWorkaroundStatus: String = "CLOSEST_SYNC active"

    /** Name of the active video decoder ('' until one is initialised); lets the UI pick a compatible surface. */
    val videoDecoder = kotlinx.coroutines.flow.MutableStateFlow("")

    fun resetSession() {
        videoDecoder.value = ""
        synchronized(lock) {
            sessionStartElapsedMs = monotonicMs()
            events.clear()
            videoDecoderName = "none"
            audioDecoderName = "none"
            droppedFrames = 0L
            lastError = "none"
            seekWorkaroundStatus = "not needed"
        }
    }

    fun record(message: String) {
        synchronized(lock) {
            val now = monotonicMs()
            if (sessionStartElapsedMs == 0L) sessionStartElapsedMs = now
            val sec = ((now - sessionStartElapsedMs).coerceAtLeast(0L)) / 1000.0
            val line = "[+${"%.1f".format(Locale.US, sec)}s] $message"
            if (events.size >= MAX_EVENTS) events.removeFirst()
            events.addLast(line)
        }
    }

    fun recordSeekRequest(requestedMs: Long, durationMs: Long, seekable: Boolean) {
        record("seekTo requested=${fmtMs(requestedMs)} duration=${fmtMs(durationMs)} seekable=$seekable")
    }

    fun snapshotEvents(): List<String> = synchronized(lock) { events.toList() }

    fun attachTo(exo: ExoPlayer) {
        exo.addAnalyticsListener(object : AnalyticsListener {
            override fun onVideoDecoderInitialized(
                eventTime: AnalyticsListener.EventTime,
                decoderName: String,
                initializedTimestampMs: Long,
                initializationDurationMs: Long,
            ) {
                videoDecoderName = decoderName
                videoDecoder.value = decoderName
                record("video decoder: $decoderName")
            }

            override fun onAudioDecoderInitialized(
                eventTime: AnalyticsListener.EventTime,
                decoderName: String,
                initializedTimestampMs: Long,
                initializationDurationMs: Long,
            ) {
                audioDecoderName = decoderName
                record("audio decoder: $decoderName")
            }

            override fun onAudioInputFormatChanged(
                eventTime: AnalyticsListener.EventTime,
                format: androidx.media3.common.Format,
                decoderReuseEvaluation: DecoderReuseEvaluation?,
            ) {
                record("audio format: ${format.sampleMimeType ?: "?"} ${format.sampleRate}Hz ${format.channelCount}ch")
            }

            override fun onAudioSinkError(eventTime: AnalyticsListener.EventTime, audioSinkError: Exception) {
                record("audio sink error: ${audioSinkError.javaClass.simpleName} ${audioSinkError.message}")
            }

            override fun onAudioUnderrun(
                eventTime: AnalyticsListener.EventTime,
                bufferSize: Int,
                bufferSizeMs: Long,
                elapsedSinceLastFeedMs: Long,
            ) {
                record("audio underrun: buffer=${bufferSizeMs}ms lastFeed=${elapsedSinceLastFeedMs}ms")
            }

            override fun onDroppedVideoFrames(
                eventTime: AnalyticsListener.EventTime,
                droppedFrames: Int,
                elapsedMs: Long,
            ) {
                this@PlaybackDiagnostics.droppedFrames += droppedFrames.toLong()
                if (droppedFrames > 0) record("dropped frames: +$droppedFrames")
            }

            override fun onVideoInputFormatChanged(
                eventTime: AnalyticsListener.EventTime,
                format: androidx.media3.common.Format,
                decoderReuseEvaluation: DecoderReuseEvaluation?,
            ) {
                if (format.width > 0 && format.height > 0) {
                    record("video format: ${format.sampleMimeType ?: "?"} ${format.width}x${format.height}")
                }
            }
        })

        exo.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                val label = when (playbackState) {
                    Player.STATE_IDLE -> "IDLE"
                    Player.STATE_BUFFERING -> "BUFFERING"
                    Player.STATE_READY -> "READY"
                    Player.STATE_ENDED -> "ENDED"
                    else -> "UNKNOWN($playbackState)"
                }
                record("state $label")
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                val tag = when (reason) {
                    Player.DISCONTINUITY_REASON_SEEK -> "SEEK"
                    Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT -> "SEEK_ADJ"
                    Player.DISCONTINUITY_REASON_AUTO_TRANSITION -> "AUTO"
                    Player.DISCONTINUITY_REASON_REMOVE -> "REMOVE"
                    Player.DISCONTINUITY_REASON_SKIP -> "SKIP"
                    else -> "OTHER($reason)"
                }
                record("jump $tag: ${fmtMs(oldPosition.positionMs)} -> ${fmtMs(newPosition.positionMs)}")
            }

            override fun onPlayerError(error: PlaybackException) {
                lastError = "${error.errorCodeName}: ${error.message ?: ""}".trim()
                record("error $lastError")
            }
        })
    }

    fun formatReport(
        appVersionName: String,
        appVersionCode: Int,
        flavor: String,
        title: String,
        pathOrUri: String,
        sizeBytes: Long,
        mimeType: String,
        mediaStoreDurationMs: Long,
        width: Int,
        height: Int,
        isVault: Boolean,
        container: ContainerReport?,
        player: ExoPlayer?,
        seekParamsLabel: String,
    ): String = buildString {
        appendLine("=== HD Player diagnostic report ===")
        appendLine("App: $appVersionName (code $appVersionCode, $flavor)")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}), ABI ${Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"}")
        appendLine()
        appendLine("--- File ---")
        if (isVault) {
            appendLine("Title: [REDACTED - Private Vault]")
            appendLine("Path: [REDACTED - AES-256-GCM Vault]")
        } else {
            appendLine("Title: $title")
            appendLine("Path: $pathOrUri")
        }
        if (sizeBytes > 0L) {
            val mb = sizeBytes / (1024.0 * 1024.0)
            appendLine("Size: $sizeBytes bytes (${"%.1f".format(Locale.US, mb)} MB)")
        }
        appendLine("MediaStore: mime=$mimeType duration=${fmtMs(mediaStoreDurationMs)} ${if (width > 0 && height > 0) "${width}x${height}" else "unknown"}")
        if (container != null) {
            appendLine("Container: ${container.containerLabel}")
            container.clusterCount?.let { appendLine("Clusters: $it") }
            if (container.topLevelElements.isNotEmpty()) {
                appendLine("Top-level elements: ${container.topLevelElements.joinToString(", ")}")
            }
            if (container.docType != null) {
                val startStr = if (container.startSeekHeadEntries.isEmpty()) "none"
                else container.startSeekHeadEntries.joinToString(", ") { "${it.elementName}@${it.fileOffset}" }
                val lateStr = if (container.lateSeekHeadEntries.isEmpty()) "none"
                else container.lateSeekHeadEntries.joinToString(", ") { "${it.elementName}@${it.fileOffset}" }
                appendLine("SeekHead at start of file: $startStr")
                appendLine("SeekHead after video data: $lateStr")
            }
            container.cuesPosition?.let { appendLine("Index/Cues position: $it") }
            appendLine("Seek index verdict: ${container.seekIndexVerdict}")
        }
        appendLine()
        appendLine("--- Player ---")
        if (player != null) {
            val st = when (player.playbackState) {
                Player.STATE_IDLE -> "IDLE"
                Player.STATE_BUFFERING -> "BUFFERING"
                Player.STATE_READY -> "READY"
                Player.STATE_ENDED -> "ENDED"
                else -> "UNKNOWN"
            }
            val dur = player.duration.coerceAtLeast(0L)
            appendLine("State: $st, playWhenReady=${player.playWhenReady}, isPlaying=${player.isPlaying}")
            appendLine("Position: ${fmtMs(player.currentPosition.coerceAtLeast(0L))} / ${fmtMs(dur)} (buffered to ${fmtMs(player.bufferedPosition.coerceAtLeast(0L))})")
            appendLine("Seekable (player): ${player.isCurrentMediaItemSeekable}")
            appendLine("Speed: ${player.playbackParameters.speed}")
            appendLine("Seek params: $seekParamsLabel")
        } else {
            appendLine("State: detached")
        }
        appendLine("HD Player MKV seek workaround: $seekWorkaroundStatus")
        appendLine("Video decoder: $videoDecoderName")
        appendLine("Audio decoder: $audioDecoderName")
        appendLine("Dropped frames: $droppedFrames")
        appendLine("Last error: $lastError")
        appendLine()
        appendLine("--- Tracks ---")
        if (player != null) {
            player.currentTracks.groups.forEachIndexed { gIdx, grp ->
                val typeName = when (grp.type) {
                    C.TRACK_TYPE_VIDEO -> "VIDEO"
                    C.TRACK_TYPE_AUDIO -> "AUDIO"
                    C.TRACK_TYPE_TEXT -> "TEXT"
                    else -> "OTHER"
                }
                for (tIdx in 0 until grp.length) {
                    val fmt = grp.getTrackFormat(tIdx)
                    val extra = when (grp.type) {
                        C.TRACK_TYPE_VIDEO -> " ${fmt.width}x${fmt.height} fps=${fmt.frameRate}"
                        C.TRACK_TYPE_AUDIO -> " ${fmt.channelCount}ch ${fmt.sampleRate}Hz"
                        else -> ""
                    }
                    appendLine(
                        "$typeName #$gIdx.$tIdx supported=${grp.isTrackSupported(tIdx)} selected=${grp.isTrackSelected(tIdx)} " +
                            "mime=${fmt.sampleMimeType ?: "unknown"} codecs=${fmt.codecs ?: "unknown"} " +
                            "lang=${fmt.language ?: "und"} bitrate=${fmt.bitrate}$extra"
                    )
                }
            }
        }
        appendLine()
        appendLine("--- Recent events (oldest first) ---")
        snapshotEvents().forEach { appendLine(it) }
    }

    fun fmtMs(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val mins = (safe % 3_600_000L) / 60_000L
        val secs = (safe % 60_000L) / 1_000L
        val millis = safe % 1_000L
        return String.format(Locale.US, "%d:%02d:%02d.%03d", hours, mins, secs, millis)
    }
}
