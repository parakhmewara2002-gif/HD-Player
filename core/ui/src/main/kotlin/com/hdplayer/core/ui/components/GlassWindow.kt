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
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val blurOn = rememberCrossWindowBlurEnabled()
    // Plain white frosted glass (no colour): white veil over the blurred backdrop.
    return when {
        !blurOn -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f)
        light -> Color.White.copy(alpha = 0.66f)
        else -> Color.White.copy(alpha = 0.14f)
    }
}

/** Menu container: transparent when we paint our own frosted backdrop inside it. */
@Composable
fun glassMenuColor(): Color =
    if (!rememberCrossWindowBlurEnabled() && Build.VERSION.SDK_INT >= 26) Color.Transparent else glassContainerColor()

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
