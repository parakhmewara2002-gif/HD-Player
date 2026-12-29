package com.hdplayer.core.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/** Semantic corner-radius tokens shared across cards, sheets, pills, and dialogs. */
object HdRadius {
    val xs = 6.dp
    val sm = 10.dp
    val md = 14.dp
    val lg = 18.dp
    val xl = 24.dp
    val sheet = 28.dp
    val pill = 999.dp
}

/**
 * Centralized motion language for HD Player.
 * Honors [LocalReduceMotion] (Settings.Global.ANIMATOR_DURATION_SCALE == 0).
 */
object HdMotion {
    /** Smooth iOS-like deceleration curve with fast initial response and soft settle. */
    val iosEasing: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    // Standard durations (ms)
    const val InstantMs = 0
    const val QuickMs = 150
    const val ShortMs = 200
    const val MediumMs = 280
    const val PushMs = 420
    const val ExitMs = 240
    const val CrossfadeThumbMs = 150

    /** Critically-damped spring (no overshoot/bounce) for navigation tabs and chrome. */
    fun <T> criticalSpring(stiffness: Float = Spring.StiffnessMediumLow): SpringSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = stiffness)

    /** Subtle tactile spring for press-scale controls and thumbs. */
    fun <T> tactileSpring(stiffness: Float = Spring.StiffnessMedium): SpringSpec<T> =
        spring(dampingRatio = 0.72f, stiffness = stiffness)

    /** UIKit-like push curve: quick start, long soft landing. */
    val iosPushEasing: Easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    /** Velocity-matched push/pop tween using the shared iOS deceleration curve. */
    fun navTween(reduceMotion: Boolean, durationMs: Int = PushMs): TweenSpec<IntOffset> =
        tween(
            durationMillis = if (reduceMotion) InstantMs else durationMs,
            easing = if (durationMs == PushMs) iosPushEasing else iosEasing,
        )

    fun fadeTween(reduceMotion: Boolean, durationMs: Int = ShortMs): TweenSpec<Float> =
        tween(durationMillis = if (reduceMotion) 60 else durationMs, easing = iosEasing)

    fun <T> standardTween(reduceMotion: Boolean, durationMs: Int = ShortMs): TweenSpec<T> =
        tween(durationMillis = if (reduceMotion) 60 else durationMs, easing = iosEasing)
}

/** True when the user has disabled animations globally via system accessibility/dev settings. */
val LocalReduceMotion = staticCompositionLocalOf { false }

fun isReduceMotionEnabled(context: Context): Boolean {
    return runCatching {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
        scale == 0f
    }.getOrDefault(false)
}

@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { isReduceMotionEnabled(context) }
}
