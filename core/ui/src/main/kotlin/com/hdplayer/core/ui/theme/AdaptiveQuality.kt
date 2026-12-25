package com.hdplayer.core.ui.theme

/** Effective rendering level. Ordered from cheapest to richest. */
enum class GraphicsQuality { LOW, BALANCED, HIGH }

/** User preference. [AUTO] follows the runtime controller; the others are fixed. */
enum class GraphicsSetting(val label: String, val description: String) {
    AUTO("Auto", "Adjusts effects to this device, its temperature and smoothness."),
    HIGH("High", "Translucent glass, highlights, background blur and all motion."),
    BALANCED("Balanced", "Denser glass and no edge highlights. Motion stays on."),
    LOW("Low", "Solid surfaces, no blur, no decorative motion. Same design."),
    ;

    companion object {
        fun from(name: String): GraphicsSetting = entries.firstOrNull { it.name == name } ?: AUTO
    }
}

/** Starting level guess from hardware; frame timing corrects it afterwards. */
fun baselineQuality(lowRamDevice: Boolean, totalRamMb: Long, cores: Int): GraphicsQuality = when {
    lowRamDevice || totalRamMb < 3_200 || cores <= 4 -> GraphicsQuality.LOW
    totalRamMb < 5_500 -> GraphicsQuality.BALANCED
    else -> GraphicsQuality.HIGH
}

/**
 * Pure hysteresis logic for AUTO mode. Frames are judged in windows: several bad windows step
 * down, many more good windows (plus a cooldown) step back up, never above [baseline].
 * Thermal and memory pressure apply temporary ceilings. Not thread safe.
 */
class AdaptiveQualityController(
    private val baseline: GraphicsQuality,
    private val windowFrames: Int = 120,
    private val badRatio: Float = 0.20f,
    private val goodRatio: Float = 0.05f,
    private val badWindowsToDrop: Int = 2,
    private val goodWindowsToRise: Int = 5,
    private val cooldownMs: Long = 30_000L,
) {
    private var measured = baseline
    private var thermalCeiling = GraphicsQuality.HIGH
    private var memoryCeiling = GraphicsQuality.HIGH
    private var memoryCeilingUntilMs = 0L
    private var frames = 0
    private var slowFrames = 0
    private var badWindows = 0
    private var goodWindows = 0
    private var lastChangeMs = 0L
    private var drops = 0

    val quality: GraphicsQuality
        get() = minOf(measured, thermalCeiling, memoryCeiling)

    fun onFrame(durationNanos: Long, budgetNanos: Long, nowMs: Long) {
        if (memoryCeiling != GraphicsQuality.HIGH && nowMs >= memoryCeilingUntilMs) {
            memoryCeiling = GraphicsQuality.HIGH
        }
        frames++
        if (durationNanos > budgetNanos + budgetNanos / 2) slowFrames++
        if (frames < windowFrames) return
        val ratio = slowFrames.toFloat() / frames
        frames = 0
        slowFrames = 0
        when {
            ratio >= badRatio -> { badWindows++; goodWindows = 0 }
            ratio <= goodRatio -> { goodWindows++; badWindows = 0 }
            else -> { badWindows = 0; goodWindows = 0 }
        }
        if (badWindows >= badWindowsToDrop && measured != GraphicsQuality.LOW) {
            measured = GraphicsQuality.entries[measured.ordinal - 1]
            drops++
            settle(nowMs)
        } else if (
            goodWindows >= goodWindowsToRise && measured < baseline &&
            // Each earlier drop lengthens the wait, so a borderline device stops oscillating.
            nowMs - lastChangeMs >= cooldownMs * drops.coerceAtLeast(1)
        ) {
            measured = GraphicsQuality.entries[measured.ordinal + 1]
            settle(nowMs)
        }
    }

    private fun settle(nowMs: Long) {
        lastChangeMs = nowMs
        badWindows = 0
        goodWindows = 0
    }

    fun onThermal(ceiling: GraphicsQuality) {
        thermalCeiling = ceiling
    }

    fun onMemoryPressure(ceiling: GraphicsQuality, nowMs: Long) {
        memoryCeiling = ceiling
        memoryCeilingUntilMs = nowMs + cooldownMs * 2
    }
}
