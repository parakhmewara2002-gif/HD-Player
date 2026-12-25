package com.hdplayer.core.ui.theme

import android.app.Activity
import android.app.ActivityManager
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.FrameMetrics
import android.view.Window
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/** Effect switches derived from a quality level. Layout, colors and type never change. */
@Immutable
data class GraphicsProfile(
    val quality: GraphicsQuality,
    val glassAlpha: Float,
    val glassHighlight: Boolean,
    val backgroundBlur: Boolean,
    val decorativeMotion: Boolean,
) {
    companion object {
        fun of(quality: GraphicsQuality): GraphicsProfile = when (quality) {
            GraphicsQuality.HIGH -> GraphicsProfile(quality, 0.78f, true, true, true)
            GraphicsQuality.BALANCED -> GraphicsProfile(quality, 0.92f, false, true, true)
            GraphicsQuality.LOW -> GraphicsProfile(quality, 1f, false, false, false)
        }
    }
}

val LocalGraphicsProfile = staticCompositionLocalOf { GraphicsProfile.of(GraphicsQuality.BALANCED) }

/**
 * Process-wide AUTO quality state. Frame metrics are only delivered while the UI is drawing,
 * so monitoring costs nothing when idle and needs no service. Main thread only.
 */
object AdaptiveGraphicsEngine {
    private var controller: AdaptiveQualityController? = null

    var autoQuality by mutableStateOf(GraphicsQuality.BALANCED)
        private set

    fun resolve(setting: GraphicsSetting): GraphicsQuality = when (setting) {
        GraphicsSetting.AUTO -> autoQuality
        GraphicsSetting.HIGH -> GraphicsQuality.HIGH
        GraphicsSetting.BALANCED -> GraphicsQuality.BALANCED
        GraphicsSetting.LOW -> GraphicsQuality.LOW
    }

    fun init(context: Context) {
        if (controller != null) return
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
        val baseline = baselineQuality(
            lowRamDevice = manager.isLowRamDevice,
            totalRamMb = memory.totalMem / (1024 * 1024),
            cores = Runtime.getRuntime().availableProcessors(),
        )
        controller = AdaptiveQualityController(baseline).also { autoQuality = it.quality }
    }

    /** Starts observing [activity]; invoke the returned function to stop. */
    fun monitor(activity: Activity): () -> Unit {
        init(activity)
        val state = controller ?: return {}
        val handler = Handler(Looper.getMainLooper())
        @Suppress("DEPRECATION")
        val refreshRate = activity.windowManager.defaultDisplay.refreshRate.takeIf { it > 1f } ?: 60f
        // Judge against 60 fps at most: missing 120 Hz alone must not strip effects.
        val budgetNanos = (1_000_000_000L / refreshRate.coerceAtMost(60f)).toLong()

        val frames = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
            if (metrics.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 0L) {
                state.onFrame(
                    metrics.getMetric(FrameMetrics.TOTAL_DURATION),
                    budgetNanos,
                    SystemClock.elapsedRealtime(),
                )
                autoQuality = state.quality
            }
        }
        activity.window.addOnFrameMetricsAvailableListener(frames, handler)

        val memory = object : ComponentCallbacks2 {
            override fun onTrimMemory(level: Int) {
                @Suppress("DEPRECATION")
                val ceiling = when (level) {
                    ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> GraphicsQuality.LOW
                    ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> GraphicsQuality.BALANCED
                    else -> return
                }
                state.onMemoryPressure(ceiling, SystemClock.elapsedRealtime())
                autoQuality = state.quality
            }

            override fun onConfigurationChanged(newConfig: Configuration) = Unit

            @Deprecated("Deprecated in Java")
            override fun onLowMemory() {
                state.onMemoryPressure(GraphicsQuality.LOW, SystemClock.elapsedRealtime())
                autoQuality = state.quality
            }
        }
        activity.registerComponentCallbacks(memory)

        var stopThermal: () -> Unit = {}
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val power = activity.getSystemService(Context.POWER_SERVICE) as PowerManager
            val thermal = PowerManager.OnThermalStatusChangedListener { status ->
                state.onThermal(
                    when {
                        status >= PowerManager.THERMAL_STATUS_SEVERE -> GraphicsQuality.LOW
                        status >= PowerManager.THERMAL_STATUS_MODERATE -> GraphicsQuality.BALANCED
                        else -> GraphicsQuality.HIGH
                    },
                )
                autoQuality = state.quality
            }
            power.addThermalStatusListener(activity.mainExecutor, thermal)
            stopThermal = { power.removeThermalStatusListener(thermal) }
        }

        return {
            activity.window.removeOnFrameMetricsAvailableListener(frames)
            activity.unregisterComponentCallbacks(memory)
            stopThermal()
        }
    }
}
