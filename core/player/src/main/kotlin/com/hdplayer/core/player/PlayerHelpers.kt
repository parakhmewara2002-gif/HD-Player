package com.hdplayer.core.player

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.net.Uri
import android.os.Build
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

enum class AspectRatioMode(val label: String, val ratioValue: Float? = null) {
    FIT("Fit"),
    FILL("Fill"),
    STRETCH("Stretch"),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_4_3("4:3", 4f / 3f),
    RATIO_18_9("18:9", 18f / 9f),
    RATIO_21_9("21:9", 21f / 9f),
    ORIGINAL("Original"),
}

/** Clean-room Visual Enhancer & Color Filter modes matching XPlayer's mutual-exclusion flow. */
enum class VisualFilterMode(val label: String, val description: String, val isEnhancer: Boolean, val isColorBlind: Boolean) {
    OFF("Original", "Original video colors", false, false),
    CLARITY("Clarity", "Boosts contrast slightly for soft or low-res clips", true, false),
    HDR("HDR", "Richer saturation and dynamic contrast look", true, false),
    ULTRA_CLEAR("Ultra Clear", "Strong contrast and crispness for dull or hazy video", true, false),
    ARCTIC("Arctic Blue", "Cool, icy tones with deeper blues", true, false),
    WARM("Warm Glow", "Warm golden tones for a cosy, sunset look", true, false),
    RG("Red - Green", "Shifts red/green separation for colorblind viewing", false, true),
    GR("Green - Red", "Shifts green/red separation for colorblind viewing", false, true),
    BY("Blue - Yellow", "Shifts blue/yellow separation for colorblind viewing", false, true);

    /** Returns a 4x5 row-major ColorMatrix array (or null when OFF). */
    fun colorMatrixArray(): FloatArray? = when (this) {
        OFF -> null
        CLARITY -> floatArrayOf(
            1.14f, 0f, 0f, 0f, -12f,
            0f, 1.14f, 0f, 0f, -12f,
            0f, 0f, 1.14f, 0f, -12f,
            0f, 0f, 0f, 1f, 0f,
        )
        HDR -> floatArrayOf(
            1.28f, -0.10f, -0.04f, 0f, -10f,
            -0.06f, 1.24f, -0.06f, 0f, -10f,
            -0.04f, -0.10f, 1.28f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f,
        )
        ULTRA_CLEAR -> floatArrayOf(
            1.24f, -0.05f, -0.02f, 0f, -22f,
            -0.03f, 1.22f, -0.03f, 0f, -22f,
            -0.02f, -0.05f, 1.24f, 0f, -22f,
            0f, 0f, 0f, 1f, 0f,
        )
        ARCTIC -> floatArrayOf(
            0.92f, 0f, 0f, 0f, -6f,
            0f, 1.02f, 0.04f, 0f, 0f,
            0.02f, 0.06f, 1.16f, 0f, 8f,
            0f, 0f, 0f, 1f, 0f,
        )
        WARM -> floatArrayOf(
            1.14f, 0.03f, 0f, 0f, 8f,
            0f, 1.04f, 0f, 0f, 2f,
            0f, 0f, 0.84f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f,
        )
        RG -> floatArrayOf(
            0.80f, 0.20f, 0.00f, 0f, 0f,
            0.26f, 0.74f, 0.00f, 0f, 0f,
            0.00f, 0.22f, 0.78f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        GR -> floatArrayOf(
            0.65f, 0.35f, 0.00f, 0f, 0f,
            0.15f, 0.85f, 0.00f, 0f, 0f,
            0.00f, 0.10f, 0.90f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        BY -> floatArrayOf(
            0.95f, 0.05f, 0.00f, 0f, 0f,
            0.00f, 0.65f, 0.35f, 0f, 0f,
            0.00f, 0.35f, 0.65f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    fun conflictsWith(target: VisualFilterMode): Boolean =
        (isEnhancer && target.isColorBlind) || (isColorBlind && target.isEnhancer)
}

/** Customizable bottom quick-bar button slots (max 4 shown simultaneously on small screens). */
enum class PlayerQuickButton(val label: String) {
    SPEED("Speed"),
    SUBS("Subs"),
    RATIO("Ratio"),
    PIP("PiP"),
    ROTATE("Rotate"),
    AUDIO("Audio"),
    BOOKMARK("Mark"),
    FILTER("Filter"),
    SLEEP("Timer"),
    REPEAT("Loop"),
    BG_PLAY("BG"),
    ;

    companion object {
        val DEFAULT_SLOTS = listOf(SPEED, SUBS, RATIO, PIP)

        fun fromCsv(csv: String): List<PlayerQuickButton> {
            val parsed = csv.split(",")
                .mapNotNull { token -> entries.firstOrNull { it.name == token.trim() } }
                .distinct()
                .take(4)
            return if (parsed.size == 4) parsed else DEFAULT_SLOTS
        }

        fun toCsv(list: List<PlayerQuickButton>): String = list.distinct().take(4).joinToString(",") { it.name }
    }
}

data class EqualizerBand(
    val index: Short,
    val centerFreqHz: Int,
    val minMb: Short,
    val maxMb: Short,
    val levelMb: Short,
)

data class EqualizerSnapshot(
    val supported: Boolean = false,
    val enabled: Boolean = false,
    val bands: List<EqualizerBand> = emptyList(),
    val bassBoostStrength: Short = 0,
    val loudnessGainMb: Int = 0,
    val virtualizerStrength: Short = 0,
    val reverbPreset: Short = 0,
    val statusNote: String = "",
)

/**
 * Dynamic audio FX controller bound to ExoPlayer.audioSessionId.
 * Queries supported band count & level ranges dynamically on API 24–27.
 * Gracefully reports unsupported hardware rather than crashing.
 */
@Singleton
class EqualizerController @Inject constructor() {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var virtualizer: Virtualizer? = null
    private var presetReverb: PresetReverb? = null
    private var attachedSessionId: Int = 0
    private var enabled: Boolean = false
    private var desiredBands: Map<Short, Short> = emptyMap()
    private var desiredBass: Short = 0
    private var desiredLoudness: Int = 0
    private var volumeBoostGainMb: Int = 0
    private var desiredVirtualizer: Short = 0
    private var desiredReverb: Short = 0

    @Synchronized
    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == attachedSessionId) return
        release()
        attachedSessionId = audioSessionId
        runCatching {
            equalizer = Equalizer(0, audioSessionId).apply {
                this.enabled = this@EqualizerController.enabled
                desiredBands.forEach { (idx, lvl) ->
                    if (idx < numberOfBands) {
                        val range = bandLevelRange
                        setBandLevel(idx, lvl.coerceIn(range[0], range[1]))
                    }
                }
            }
        }
        runCatching {
            bassBoost = BassBoost(0, audioSessionId).apply {
                this.enabled = this@EqualizerController.enabled
                if (strengthSupported) setStrength(desiredBass.coerceIn(0, 1000))
            }
        }
        runCatching {
            val totalGain = (desiredLoudness + volumeBoostGainMb).coerceIn(0, 2000)
            loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                this.enabled = this@EqualizerController.enabled || volumeBoostGainMb > 0
                setTargetGain(totalGain)
            }
        }
        runCatching {
            @Suppress("DEPRECATION")
            virtualizer = Virtualizer(0, audioSessionId).apply {
                this.enabled = this@EqualizerController.enabled
                if (strengthSupported) setStrength(desiredVirtualizer.coerceIn(0, 1000))
            }
        }
        runCatching {
            presetReverb = PresetReverb(0, audioSessionId).apply {
                this.enabled = this@EqualizerController.enabled
                preset = desiredReverb.coerceIn(0, 6)
            }
        }
    }

    @Synchronized
    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled }
        runCatching { loudnessEnhancer?.enabled = enabled || volumeBoostGainMb > 0 }
        runCatching { virtualizer?.enabled = enabled }
        runCatching { presetReverb?.enabled = enabled }
    }

    @Synchronized
    fun setBandLevel(bandIndex: Short, levelMb: Short) {
        desiredBands = desiredBands + (bandIndex to levelMb)
        val eq = equalizer ?: return
        runCatching {
            val range = eq.bandLevelRange
            eq.setBandLevel(bandIndex, levelMb.coerceIn(range[0], range[1]))
        }
    }

    @Synchronized
    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000).toShort()
        desiredBass = clamped
        runCatching {
            val bb = bassBoost ?: return@runCatching
            if (bb.strengthSupported) bb.setStrength(clamped)
        }
    }

    @Synchronized
    fun setLoudnessGain(gainMb: Int) {
        val clamped = gainMb.coerceIn(0, 1500)
        desiredLoudness = clamped
        runCatching { loudnessEnhancer?.setTargetGain((desiredLoudness + volumeBoostGainMb).coerceIn(0, 2000)) }
    }

    /** Additive player volume boost (100%..200% gesture) that preserves the user's EQ loudness preset! */
    @Synchronized
    fun setVolumeBoostGain(gainMb: Int) {
        volumeBoostGainMb = gainMb.coerceIn(0, 1200)
        runCatching {
            loudnessEnhancer?.apply {
                enabled = this@EqualizerController.enabled || volumeBoostGainMb > 0
                setTargetGain((desiredLoudness + volumeBoostGainMb).coerceIn(0, 2000))
            }
        }
    }

    @Synchronized
    fun setVirtualizer(strength: Int) {
        val clamped = strength.coerceIn(0, 1000).toShort()
        desiredVirtualizer = clamped
        runCatching {
            val v = virtualizer ?: return@runCatching
            if (v.strengthSupported) v.setStrength(clamped)
        }
    }

    @Synchronized
    fun setReverbPreset(preset: Int) {
        val clamped = preset.coerceIn(0, 6).toShort()
        desiredReverb = clamped
        runCatching { presetReverb?.preset = clamped }
    }

    @Synchronized
    fun snapshot(): EqualizerSnapshot {
        val eq = equalizer
        val dynNote = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            "API ${Build.VERSION.SDK_INT}: hardware equalizer active"
        } else {
            "API ${Build.VERSION.SDK_INT}: dynamic ${eq?.numberOfBands ?: 0}-band equalizer"
        }
        if (eq == null) {
            return EqualizerSnapshot(
                supported = false,
                enabled = enabled,
                bands = defaultPlaceholderBands(),
                bassBoostStrength = desiredBass,
                loudnessGainMb = desiredLoudness,
                virtualizerStrength = desiredVirtualizer,
                reverbPreset = desiredReverb,
                statusNote = if (attachedSessionId == 0) "Start playing a video to bind audio FX" else "Device does not expose Equalizer effect",
            )
        }
        return runCatching {
            val range = eq.bandLevelRange
            val bands = (0 until eq.numberOfBands).map { i ->
                val idx = i.toShort()
                EqualizerBand(
                    index = idx,
                    centerFreqHz = (eq.getCenterFreq(idx) / 1000),
                    minMb = range[0],
                    maxMb = range[1],
                    levelMb = eq.getBandLevel(idx),
                )
            }
            EqualizerSnapshot(
                supported = true,
                enabled = eq.enabled,
                bands = bands,
                bassBoostStrength = desiredBass,
                loudnessGainMb = desiredLoudness,
                virtualizerStrength = desiredVirtualizer,
                reverbPreset = desiredReverb,
                statusNote = dynNote,
            )
        }.getOrElse {
            EqualizerSnapshot(supported = false, enabled = enabled, statusNote = "Equalizer unavailable on this output")
        }
    }

    @Synchronized
    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudnessEnhancer?.release() }
        runCatching { virtualizer?.release() }
        runCatching { presetReverb?.release() }
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
        virtualizer = null
        presetReverb = null
        attachedSessionId = 0
    }

    private fun defaultPlaceholderBands(): List<EqualizerBand> = listOf(
        EqualizerBand(0, 60, -1500, 1500, 0),
        EqualizerBand(1, 230, -1500, 1500, 0),
        EqualizerBand(2, 910, -1500, 1500, 0),
        EqualizerBand(3, 3600, -1500, 1500, 0),
        EqualizerBand(4, 14000, -1500, 1500, 0),
    )
}

/** Pure A-B repeat bounds helper (unit-testable). */
data class AbRepeatBounds(val startMs: Long? = null, val endMs: Long? = null) {
    val isActive: Boolean get() = startMs != null && endMs != null && endMs > startMs

    fun shouldLoop(positionMs: Long): Boolean {
        val end = endMs ?: return false
        return isActive && positionMs >= end
    }
}

/** Bounded LRU video frame preview extractor running off the main thread. */
class ThumbnailExtractor(private val context: Context) {
    private val cacheDir: File get() = File(context.cacheDir, "thumbs").apply { mkdirs() }
    private val memoryCache = object : LruCache<String, Bitmap>(24) {}

    suspend fun extractFrame(uri: Uri, timeMs: Long): Bitmap? = withContext(Dispatchers.IO) {
        val bucketMs = (timeMs / 2000L) * 2000L
        val key = "${uri.hashCode()}_$bucketMs"
        memoryCache.get(key)?.let { return@withContext it }
        runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val frame = retriever.getFrameAtTime(bucketMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (frame != null) {
                    val scaled = Bitmap.createScaledBitmap(frame, 192, 108, true)
                    if (scaled != frame) frame.recycle()
                    memoryCache.put(key, scaled)
                    scaled
                } else {
                    null
                }
            } finally {
                retriever.release()
            }
        }.getOrNull()
    }

    fun clearCache() {
        memoryCache.evictAll()
        cacheDir.listFiles()?.forEach { it.delete() }
    }
}
