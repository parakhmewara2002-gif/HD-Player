package com.hdplayer.core.player

import android.os.Build
import android.view.Display
import android.view.Surface
import android.view.Window
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Matches display refresh rate (24/25/30/60 Hz etc.) to the active video's frame rate.
 * Uses Surface.setFrameRate (API 30+/31+) when a Surface is available and falls back to
 * preferredDisplayModeId matching (API 23+) cleanly without throwing on unsupported panels.
 */
object FrameRateMatcher {
    fun apply(
        window: Window?,
        surface: Surface?,
        frameRateFps: Float,
        enabled: Boolean,
    ): String {
        if (window == null) return "no-window"
        if (!enabled || frameRateFps <= 1f || frameRateFps > 240f) {
            clear(window, surface)
            return "default"
        }

        // 1. Prefer Surface.setFrameRate on Android 11+ (API 30+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && surface != null && surface.isValid) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    surface.setFrameRate(
                        frameRateFps,
                        Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE,
                        Surface.CHANGE_FRAME_RATE_ALWAYS,
                    )
                } else {
                    surface.setFrameRate(
                        frameRateFps,
                        Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE,
                    )
                }
            }
        }

        // 2. Also pick closest matching Display.Mode (exact or integer multiple within 1% tolerance).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                runCatching { window.context.display }.getOrNull()
            } else {
                @Suppress("DEPRECATION")
                window.windowManager?.defaultDisplay
            }
            val currentMode = display?.mode
            val modes = display?.supportedModes
            if (currentMode != null && !modes.isNullOrEmpty()) {
                val sameRes = modes.filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                val best = pickBestRefreshMode(sameRes, frameRateFps)
                if (best != null && best.modeId != window.attributes.preferredDisplayModeId) {
                    runCatching {
                        val lp = window.attributes
                        lp.preferredDisplayModeId = best.modeId
                        window.attributes = lp
                        return "${best.refreshRate.roundToInt()}Hz (video ${"%.2f".format(frameRateFps)}fps)"
                    }
                }
            }
        }
        return "surface ${"%.2f".format(frameRateFps)}fps"
    }

    fun clear(window: Window?, surface: Surface?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && surface != null && surface.isValid) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    surface.setFrameRate(
                        0f,
                        Surface.FRAME_RATE_COMPATIBILITY_DEFAULT,
                        Surface.CHANGE_FRAME_RATE_ONLY_IF_SEAMLESS,
                    )
                } else {
                    surface.setFrameRate(0f, Surface.FRAME_RATE_COMPATIBILITY_DEFAULT)
                }
            }
        }
        if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val lp = window.attributes
                if (lp.preferredDisplayModeId != 0) {
                    lp.preferredDisplayModeId = 0
                    window.attributes = lp
                }
            }
        }
    }

    private fun pickBestRefreshMode(modes: List<Display.Mode>, fps: Float): Display.Mode? {
        if (modes.isEmpty() || fps <= 0f) return null
        // Exact match first (within 1%), then clean integer multiple (e.g. 24fps -> 48/72/120Hz).
        val exact = modes.filter { abs(it.refreshRate - fps) / fps <= 0.015f }
            .minByOrNull { abs(it.refreshRate - fps) }
        if (exact != null) return exact

        return modes.filter { mode ->
            val ratio = mode.refreshRate / fps
            ratio >= 1.98f && abs(ratio - ratio.roundToInt()) <= 0.02f
        }.minByOrNull { it.refreshRate }
    }
}
