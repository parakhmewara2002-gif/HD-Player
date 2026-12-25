package com.hdplayer.core.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class AdaptiveQualityTest {
    private val budget = 16_000_000L
    private var now = 0L

    private fun AdaptiveQualityController.windows(count: Int, slow: Boolean) {
        repeat(count * 10) {
            now += 16
            onFrame(if (slow) budget * 3 else budget / 2, budget, now)
        }
    }

    private fun controller(baseline: GraphicsQuality = GraphicsQuality.HIGH) = AdaptiveQualityController(
        baseline, windowFrames = 10, badWindowsToDrop = 2, goodWindowsToRise = 3, cooldownMs = 1_000,
    )

    @Test fun baselineFollowsHardware() {
        assertEquals(GraphicsQuality.LOW, baselineQuality(true, 8_000, 8))
        assertEquals(GraphicsQuality.LOW, baselineQuality(false, 2_800, 8))
        assertEquals(GraphicsQuality.BALANCED, baselineQuality(false, 3_800, 8))
        assertEquals(GraphicsQuality.HIGH, baselineQuality(false, 7_600, 8))
    }

    @Test fun oneBadWindowIsNotSustained() {
        val c = controller()
        c.windows(1, slow = true)
        c.windows(1, slow = false)
        c.windows(1, slow = true)
        assertEquals(GraphicsQuality.HIGH, c.quality)
    }

    @Test fun sustainedJankStepsDownOneLevelAtATime() {
        val c = controller()
        c.windows(2, slow = true)
        assertEquals(GraphicsQuality.BALANCED, c.quality)
        c.windows(2, slow = true)
        assertEquals(GraphicsQuality.LOW, c.quality)
        c.windows(4, slow = true)
        assertEquals(GraphicsQuality.LOW, c.quality)
    }

    @Test fun recoveryNeedsCooldownAndStopsAtBaseline() {
        val c = controller(GraphicsQuality.BALANCED)
        c.windows(2, slow = true)
        c.windows(3, slow = false)
        assertEquals(GraphicsQuality.LOW, c.quality)
        now += 2_000
        c.windows(3, slow = false)
        assertEquals(GraphicsQuality.BALANCED, c.quality)
        now += 60_000
        c.windows(10, slow = false)
        assertEquals(GraphicsQuality.BALANCED, c.quality)
    }

    @Test fun thermalAndMemoryCeilingsAreTemporary() {
        val c = controller()
        c.onThermal(GraphicsQuality.LOW)
        assertEquals(GraphicsQuality.LOW, c.quality)
        c.onThermal(GraphicsQuality.HIGH)
        assertEquals(GraphicsQuality.HIGH, c.quality)
        c.onMemoryPressure(GraphicsQuality.BALANCED, now)
        assertEquals(GraphicsQuality.BALANCED, c.quality)
        now += 5_000
        c.windows(1, slow = false)
        assertEquals(GraphicsQuality.HIGH, c.quality)
    }

    @Test fun unknownGraphicsSettingFallsBackToAuto() {
        assertEquals(GraphicsSetting.AUTO, GraphicsSetting.from("junk"))
    }
}
