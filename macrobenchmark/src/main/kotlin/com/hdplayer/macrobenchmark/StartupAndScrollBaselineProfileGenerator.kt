package com.hdplayer.macrobenchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates startup + tab-navigation + library-scroll Baseline Profile for HD Player.
 * Run on a physical Android device or emulator (requires adb):
 *   ./gradlew :macrobenchmark:connectedBenchmarkAndroidTest
 * Then copy the generated baseline-prof.txt into app/src/main/baseline-prof.txt.
 */
@RunWith(AndroidJUnit4::class)
class StartupAndScrollBaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(
        packageName = "com.hdplayer.video",
        includeInStartupProfile = true,
    ) {
        pressHome()
        startActivityAndWait()

        device.wait(Until.hasObject(By.text("Folders")), 5_000)
        // Exercise home tab switches (HorizontalPager) and list scrolling.
        device.findObject(By.text("Videos"))?.click()
        device.waitForIdle()
        device.findObject(By.scrollable(true))?.scroll(Direction.DOWN, 0.8f)
        device.findObject(By.text("Music"))?.click()
        device.waitForIdle()
        device.findObject(By.text("Folders"))?.click()
        device.waitForIdle()
    }
}
