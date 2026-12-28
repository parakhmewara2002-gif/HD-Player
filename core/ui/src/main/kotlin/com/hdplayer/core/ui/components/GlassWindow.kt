package com.hdplayer.core.ui.components

import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.hdplayer.core.ui.theme.LocalReduceMotion
import java.util.function.Consumer

/*
 * Window-level "liquid glass": the system compositor blurs whatever is behind a window (Android 12+),
 * including the video SurfaceView, so every dialog / sheet / menu / side-panel gets a real blurred backdrop.
 * When the device disables cross-window blur the surfaces become more opaque so text stays readable.
 */

@Composable
fun rememberCrossWindowBlurEnabled(): Boolean {
    if (Build.VERSION.SDK_INT < 31) return false
    val context = LocalContext.current
    var enabled by remember {
        mutableStateOf(
            runCatching {
                (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).isCrossWindowBlurEnabled
            }.getOrDefault(false),
        )
    }
    DisposableEffect(context) {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val listener = Consumer<Boolean> { enabled = it }
        runCatching { wm.addCrossWindowBlurEnabledListener(context.mainExecutor, listener) }
        onDispose { runCatching { wm.removeCrossWindowBlurEnabledListener(listener) } }
    }
    return enabled
}

/** Container colour for glass dialogs/sheets/menus: see-through when blur works, frosted-solid when it doesn't. */
@Composable
fun glassContainerColor(): Color {
    val base = MaterialTheme.colorScheme.surfaceContainer
    return base.copy(alpha = if (rememberCrossWindowBlurEnabled()) 0.62f else 0.94f)
}

/** Call from inside a Dialog / ModalBottomSheet / Popup content: blurs everything behind that window. */
@Composable
fun GlassWindowEffect(blurRadius: Dp = 26.dp, dim: Float = 0.20f) {
    val view = LocalView.current
    val px = with(LocalDensity.current) { blurRadius.roundToPx() }
    SideEffect {
        if (Build.VERSION.SDK_INT < 31) return@SideEffect
        runCatching {
            val dialogWindow = ((view as? DialogWindowProvider) ?: (view.parent as? DialogWindowProvider))?.window
            if (dialogWindow != null) {
                dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                val lp = dialogWindow.attributes
                lp.blurBehindRadius = px
                dialogWindow.attributes = lp
                dialogWindow.setDimAmount(dim)
            } else {
                // Compose Popup (e.g. DropdownMenu) lives in its own window added through WindowManager.
                val root = view.rootView
                val lp = root.layoutParams as? WindowManager.LayoutParams ?: return@SideEffect
                lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                lp.blurBehindRadius = px
                val wm = view.context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                wm.updateViewLayout(root, lp)
            }
        }
    }
}

/** Drop-in AlertDialog with the glass treatment (blurred background, translucent rounded container). */
@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    shape: Shape = HdDialogShape,
    containerColor: Color = glassContainerColor(),
    iconContentColor: Color = AlertDialogDefaults.iconContentColor,
    titleContentColor: Color = AlertDialogDefaults.titleContentColor,
    textContentColor: Color = AlertDialogDefaults.textContentColor,
    tonalElevation: Dp = 0.dp,
    properties: DialogProperties = DialogProperties(),
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            GlassWindowEffect()
            confirmButton()
        },
        modifier = modifier,
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = shape,
        containerColor = containerColor,
        iconContentColor = iconContentColor,
        titleContentColor = titleContentColor,
        textContentColor = textContentColor,
        tonalElevation = tonalElevation,
        properties = properties,
    )
}

/**
 * Slowly drifting pastel "mesh" gradient drawn behind a screen, so glass surfaces have something colourful to
 * refract. Static when reduce-motion is on.
 */
@Composable
fun Modifier.liquidBackdrop(): Modifier {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val reduce = LocalReduceMotion.current
    val t = rememberInfiniteTransition(label = "liquidBackdrop")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(21000, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    val b by t.animateFloat(0f, 1f, infiniteRepeatable(tween(27000, easing = LinearEasing), RepeatMode.Reverse), label = "b")
    val c by t.animateFloat(0f, 1f, infiniteRepeatable(tween(33000, easing = LinearEasing), RepeatMode.Reverse), label = "c")
    val base = if (dark) Color(0xFF0B0F1E) else Color(0xFFEFF3FF)
    val c1 = if (dark) Color(0xFF1E3A8A) else Color(0xFFA9C8FF)   // blue
    val c2 = if (dark) Color(0xFF5B21B6) else Color(0xFFD9C9FF)   // violet
    val c3 = if (dark) Color(0xFF9D2E6B) else Color(0xFFFFC9DC)   // pink
    val c4 = if (dark) Color(0xFF0E6B7C) else Color(0xFFFFFFFF)   // teal / white highlight
    return this.drawBehind {
        val pa = if (reduce) 0.5f else a
        val pb = if (reduce) 0.5f else b
        val pc = if (reduce) 0.5f else c
        val w = size.width
        val h = size.height
        val r = maxOf(w, h)
        drawRect(base)
        drawRect(Brush.radialGradient(listOf(c1.copy(alpha = 0.95f), Color.Transparent), Offset(w * (0.10f + 0.25f * pa), h * (0.12f + 0.10f * pb)), r * 0.70f))
        drawRect(Brush.radialGradient(listOf(c2.copy(alpha = 0.90f), Color.Transparent), Offset(w * (0.95f - 0.20f * pb), h * (0.18f + 0.12f * pc)), r * 0.62f))
        drawRect(Brush.radialGradient(listOf(c3.copy(alpha = 0.90f), Color.Transparent), Offset(w * (0.85f - 0.25f * pc), h * (0.88f - 0.10f * pa)), r * 0.72f))
        drawRect(Brush.radialGradient(listOf(c4.copy(alpha = if (dark) 0.55f else 0.90f), Color.Transparent), Offset(w * (0.20f + 0.20f * pc), h * (0.55f + 0.12f * pa)), r * 0.48f))
    }
}
