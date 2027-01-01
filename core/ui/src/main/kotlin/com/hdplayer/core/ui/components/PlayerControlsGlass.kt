package com.hdplayer.core.ui.components

import androidx.compose.ui.graphics.luminance
import kotlinx.coroutines.launch
import com.hdplayer.core.ui.theme.LocalReduceMotion
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import android.view.WindowManager
import android.view.Gravity
import android.graphics.drawable.GradientDrawable
import com.hdplayer.core.ui.theme.LocalGraphicsProfile
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowCompat
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.interaction.MutableInteractionSource
import android.os.Build
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Translucent glass cinema deck drawn as a soft gradient scrim.
 * Foreground content is never blurred so icons and timestamps stay sharp.
 */
@Composable
fun PlayerGlassDeck(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(0.dp),
    glassSource: GlassSourceState? = PlayerGlass.source,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (glassSource != null) {
        // Floating liquid-glass deck: the video behind it is blurred and refracted at the edges.
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(28.dp))
                .liquidGlass(
                    source = glassSource,
                    cornerRadius = 28.dp,
                    tint = Color.White.copy(alpha = if (PlayerGlass.light) 0.66f else 0.20f),
                    blurRadius = 18.dp,
                    refraction = 0.9f,
                ),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                content = content,
            )
        }
    } else {
        // The video lives on its own SurfaceView layer, so a Compose blur cannot see it: soft scrim instead.
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.82f))
                    )
                ),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 8.dp),
                content = content,
            )
        }
    }
}

/** Primary top-bar tool button (min 48x44dp target) used for the focused 5-action strip. */
@Composable
fun PlayerTopActionPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 52.dp, minHeight = 48.dp)
            .pressScale(0.92f)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (active) accentColor.copy(alpha = 0.24f) else Color(0x660E1320)
            )
            .border(
                0.75.dp,
                if (active) accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f),
                RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accentColor else Color.White,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = if (active) Color.White else Color.White.copy(alpha = 0.9f),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/** Uniform 48dp circular transport button with soft glass fill and spring press. */
@Composable
fun PlayerTransportButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    spinDegrees: Float = 0f,
) {
    val spin = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    Box(
        modifier = modifier
            .size(48.dp)
            .pressScale(0.89f)
            .clip(CircleShape)
            .background(if (filled) PlayerGlass.fill(0.12f) else Color.Transparent)
            .clickable {
                if (spinDegrees != 0f && !reduceMotion) {
                    scope.launch {
                        spin.animateTo(spinDegrees, tween(110))
                        spin.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 300f))
                    }
                }
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = PlayerGlass.content,
            modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = spin.value },
        )
    }
}

/** Hero 64dp Play/Pause button with luminous rim and damped spring press. */
@Composable
fun PlayerHeroPlayButton(
    isPlaying: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(56.dp)
            .pressScale(0.89f)
            .clip(CircleShape)
            .background(PlayerGlass.fill(0.22f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedPlayPauseIcon(isPlaying = isPlaying, tint = PlayerGlass.content, size = 34.dp)
    }
}

/** Larger 44dp-tall / 48dp-wide frosted chip for Fit/Ratio and Rotate actions. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayerGlassChip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
            .pressScale(0.91f)
            .clip(RoundedCornerShape(999.dp))
            .background(PlayerGlass.fill(0.13f))
            .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}


/** Round tool button; label underneath (when [showLabel]) and optional text inside the circle (e.g. "1X"). */
@Composable
fun PlayerToolCircle(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    centerText: String? = null,
    glass: GlassSourceState? = PlayerGlass.source,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(if (showLabel) 74.dp else 54.dp)
            .pressScale(0.92f)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .then(
                    if (glass != null) {
                        Modifier.liquidGlass(
                            source = glass,
                            cornerRadius = 27.dp,
                            tint = if (active) accentColor.copy(alpha = 0.34f) else Color.White.copy(alpha = if (PlayerGlass.light) 0.66f else 0.20f),
                            blurRadius = 10.dp,
                            refraction = 0.8f,
                        )
                    } else {
                        Modifier.background(if (active) accentColor.copy(alpha = 0.30f) else Color(0xCC1C1C1C))
                    },
                )
                .then(if (active) Modifier.border(1.2.dp, accentColor, CircleShape) else Modifier),
        ) {
            if (centerText != null) {
                Text(centerText, color = if (active) accentColor else PlayerGlass.content, fontSize = 18.sp, textAlign = TextAlign.Center)
            } else {
                Icon(icon, contentDescription = label, tint = if (active) accentColor else PlayerGlass.content, modifier = Modifier.size(26.dp))
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(label, color = Color.White, style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 1.5f), 6f)), fontSize = 11.sp, lineHeight = 13.sp, maxLines = 2, textAlign = TextAlign.Center)
        }
    }
}

/** Outlined circular action with label (used in the side panel grids). */
@Composable
fun PlayerPanelAction(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    activeColor: Color = Color(0xFF22C55E),
    onClick: () -> Unit,
) {
    val tint = when {
        !enabled -> Color.White.copy(alpha = 0.35f)
        active -> activeColor
        else -> Color.White
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .pressScale(0.93f)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(Color(0x33FFFFFF).copy(alpha = if (active) 0.22f else 0.10f))
                .border(1.dp, if (active) activeColor else Color.White.copy(alpha = 0.22f), CircleShape),
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = tint, style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 1.5f), 6f)), fontSize = 12.sp, lineHeight = 14.sp, maxLines = 2, textAlign = TextAlign.Center)
    }
}

/**
 * Right-hand panel over the video. The dialog window is sized to the panel and the system compositor blurs
 * whatever is behind it (Android 12+), including the video surface; older devices get a frosted solid panel.
 */
@Composable
fun PlayerSidePanel(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val panelWidth = maxOf(340.dp, (config.screenWidthDp * 0.52f).dp)
    val blurOn = rememberCrossWindowBlurEnabled()
    val light = androidx.compose.material3.MaterialTheme.colorScheme.background.luminance() > 0.5f
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        SideEffect {
            val w = ((view as? DialogWindowProvider) ?: (view.parent as? DialogWindowProvider))?.window ?: return@SideEffect
            WindowCompat.setDecorFitsSystemWindows(w, false)
            w.setLayout(with(density) { panelWidth.roundToPx() }, WindowManager.LayoutParams.MATCH_PARENT)
            w.setGravity(Gravity.END or Gravity.CENTER_VERTICAL)
            w.setDimAmount(0f)
            val r = with(density) { 28.dp.toPx() }
            w.setBackgroundDrawable(
                GradientDrawable().apply {
                    setColor(if (blurOn) (if (light) 0xB8FFFFFF.toInt() else 0x40FFFFFF) else if (Build.VERSION.SDK_INT >= 26) 0x00000000 else if (light) 0xF2F2F2F7.toInt() else 0xE80E1220.toInt())
                    cornerRadii = floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
                },
            )
            if (Build.VERSION.SDK_INT >= 31) w.setBackgroundBlurRadius(with(density) { 36.dp.roundToPx() })
            val c = WindowInsetsControllerCompat(w, view)
            c.hide(WindowInsetsCompat.Type.systemBars())
            c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(
            visibleState = visibleState,
            enter = slideInHorizontally(animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)) { it / 2 } + fadeIn(tween(200)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp))
                    .frostedBackdrop(!blurOn, if (light) Color.White.copy(alpha = 0.76f) else Color.Black.copy(alpha = 0.45f))
                    .displayCutoutPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 28.dp, end = 20.dp, top = 14.dp, bottom = 14.dp),
                content = content,
            )
        }
    }
}
