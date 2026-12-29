package com.hdplayer.core.ui.components

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.snap
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hdplayer.core.ui.theme.HdMotion
import com.hdplayer.core.ui.theme.LocalGraphicsProfile
import com.hdplayer.core.ui.theme.LocalReduceMotion
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Real iOS-style damped spring press-scale clickable modifier. */
fun Modifier.springClickable(
    pressedScale: Float = 0.955f,
    onClick: () -> Unit,
): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "springClickScale",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(interactionSource = src, indication = null, onClick = onClick)
}

/**
 * Pass-through iOS-style spring press feedback using non-consuming pointerInput.
 * Works on Buttons, IconButtons, Chips, Cards, FABs, and clickable rows without blocking clicks or scrolls!
 */
fun Modifier.pressScale(pressedScale: Float = 0.945f): Modifier = composed {
    var pressed by remember { androidx.compose.runtime.mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "pressScale",
    )
    val fade by animateFloatAsState(
        targetValue = if (pressed) 0.72f else 1f,
        animationSpec = tween(if (pressed) 60 else 280),
        label = "pressFade",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = fade
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                pressed = true
                try {
                    waitForUpOrCancellation()
                } finally {
                    pressed = false
                }
            }
        }
}

/**
 * 100% original handcrafted multi-layer vector folder artwork (Canvas).
 * Replaces stock Material triangle-blob Icons.Rounded.Folder with layered depth,
 * diagonal gloss rim, optional clock/SD badges, and embossed play notch.
 */
@Composable
fun CinemaFolderIcon(
    primaryColor: Color,
    count: Int = 0,
    isNew: Boolean = false,
    isRecentClock: Boolean = false,
    isSdOrSaf: Boolean = false,
    modifier: Modifier = Modifier.size(48.dp),
) {
    val tabColor = primaryColor.copy(alpha = 0.72f)
    val frontTop = primaryColor.copy(alpha = 0.98f)
    val frontBottom = Color(
        red = (primaryColor.red * 0.68f).coerceIn(0f, 1f),
        green = (primaryColor.green * 0.68f).coerceIn(0f, 1f),
        blue = (primaryColor.blue * 0.78f).coerceIn(0f, 1f),
        alpha = 1f,
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
            val w = size.width
            val h = size.height
            // Back tab
            val tabPath = Path().apply {
                moveTo(w * 0.06f, h * 0.24f)
                quadraticTo(w * 0.06f, h * 0.14f, w * 0.16f, h * 0.14f)
                lineTo(w * 0.37f, h * 0.14f)
                lineTo(w * 0.46f, h * 0.25f)
                lineTo(w * 0.86f, h * 0.25f)
                quadraticTo(w * 0.94f, h * 0.25f, w * 0.94f, h * 0.34f)
                lineTo(w * 0.94f, h * 0.80f)
                lineTo(w * 0.06f, h * 0.80f)
                close()
            }
            drawPath(tabPath, color = tabColor)
            // Paper edge hint peeking inside folder
            drawRoundRect(
                color = Color.White.copy(alpha = 0.35f),
                topLeft = Offset(w * 0.12f, h * 0.29f),
                size = Size(w * 0.76f, h * 0.16f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
            )
            // Main gradient front plate
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(frontTop, frontBottom),
                    start = Offset(0f, h * 0.30f),
                    end = Offset(w, h * 0.90f),
                ),
                topLeft = Offset(w * 0.04f, h * 0.33f),
                size = Size(w * 0.92f, h * 0.56f),
                cornerRadius = CornerRadius(w * 0.13f, w * 0.13f),
            )
            // Crisp top specular rim
            drawLine(
                color = Color.White.copy(alpha = 0.32f),
                start = Offset(w * 0.15f, h * 0.35f),
                end = Offset(w * 0.85f, h * 0.35f),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round,
            )
            // Subtle embossed center glyph (clock for Recent, SD notch for removable/SAF, play glyph otherwise)
            if (isRecentClock) {
                val cx = w * 0.50f
                val cy = h * 0.61f
                val r = w * 0.14f
                drawCircle(color = Color.White.copy(alpha = 0.92f), radius = r, center = Offset(cx, cy), style = Stroke(width = 2.2f))
                drawLine(color = Color.White.copy(alpha = 0.92f), start = Offset(cx, cy), end = Offset(cx, cy - r * 0.58f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                drawLine(color = Color.White.copy(alpha = 0.92f), start = Offset(cx, cy), end = Offset(cx + r * 0.45f, cy + r * 0.25f), strokeWidth = 2.2f, cap = StrokeCap.Round)
            } else if (isSdOrSaf) {
                val sdPath = Path().apply {
                    moveTo(w * 0.44f, h * 0.48f)
                    lineTo(w * 0.58f, h * 0.48f)
                    lineTo(w * 0.63f, h * 0.54f)
                    lineTo(w * 0.63f, h * 0.74f)
                    lineTo(w * 0.40f, h * 0.74f)
                    lineTo(w * 0.40f, h * 0.53f)
                    close()
                }
                drawPath(sdPath, color = Color.White.copy(alpha = 0.88f))
            } else {
                val play = Path().apply {
                    moveTo(w * 0.43f, h * 0.49f)
                    lineTo(w * 0.62f, h * 0.61f)
                    lineTo(w * 0.43f, h * 0.73f)
                    close()
                }
                drawPath(play, color = Color.White.copy(alpha = 0.88f))
            }
        }
        if (isNew) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 1.dp, y = 2.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF4D6D))
                    .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape),
            )
        }
    }
}

/** Animated 3-bar bouncing audio equalizer (replaces static icon on active playing tracks). */
@Composable
fun EqualizerWaveBars(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier.size(width = 16.dp, height = 14.dp),
) {
    val animate = isPlaying && LocalGraphicsProfile.current.decorativeMotion && !LocalReduceMotion.current
    val bars = if (animate) {
        val inf = rememberInfiniteTransition(label = "eqWave")
        val b1 by inf.animateFloat(
            initialValue = 0.25f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "b1",
        )
        val b2 by inf.animateFloat(
            initialValue = 0.90f,
            targetValue = 0.22f,
            animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "b2",
        )
        val b3 by inf.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.88f,
            animationSpec = infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "b3",
        )
        listOf(b1, b2, b3)
    } else {
        listOf(0.32f, 0.55f, 0.28f)
    }
    Canvas(modifier = modifier) {
        val barW = size.width / 4.8f
        val gap = (size.width - barW * 3f) / 2f
        val heights = bars
        heights.forEachIndexed { idx, frac ->
            val bh = size.height * frac
            drawRoundRect(
                color = color,
                topLeft = Offset(idx * (barW + gap), size.height - bh),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW, barW),
            )
        }
    }
}

/** Crisp scale-fade-rotate morph between Play and Pause icons. */
@Composable
fun AnimatedPlayPauseIcon(
    isPlaying: Boolean,
    tint: Color,
    size: Dp = 32.dp,
    contentDescription: String = "Play/Pause",
) {
    AnimatedContent(
        targetState = isPlaying,
        transitionSpec = {
            (fadeIn(tween(150)) + scaleIn(initialScale = 0.72f, animationSpec = spring(dampingRatio = 0.65f)))
                .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.72f))
        },
        label = "playPauseMorph",
    ) { playing ->
        Icon(
            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size),
        )
    }
}

/** Sleek shimmer skeleton list replacing generic white spinning CircularProgressIndicator. */
@Composable
fun ShimmerLoadingList(rows: Int = 6, modifier: Modifier = Modifier) {
    val shift = if (LocalGraphicsProfile.current.decorativeMotion && !LocalReduceMotion.current) {
        val inf = rememberInfiniteTransition(label = "shimmer")
        val animated by inf.animateFloat(
            initialValue = -300f,
            targetValue = 900f,
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
            label = "shift",
        )
        animated
    } else {
        -300f
    }
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(shift, 0f),
        end = Offset(shift + 300f, 120f),
    )
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        repeat(rows) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.width(104.dp).height(60.dp).clip(RoundedCornerShape(10.dp)).background(brush))
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Box(modifier = Modifier.fillMaxWidth(0.82f).height(14.dp).clip(RoundedCornerShape(6.dp)).background(brush))
                    Box(modifier = Modifier.fillMaxWidth(0.48f).height(10.dp).clip(RoundedCornerShape(6.dp)).background(brush))
                }
            }
        }
    }
}

data class SleekTabItem(val label: String, val icon: ImageVector)

/**
 * Custom flagship bottom navigation bar with a translucent glass surface that follows the graphics quality,
 * critically-damped spring icons animated via graphicsLayer (zero per-frame recomposition), and haptic tick.
 */
@Composable
fun SleekBottomTabBar(
    items: List<SleekTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    containerColor: Color,
    accentColor: Color,
    unselectedColor: Color,
    dividerColor: Color = MaterialTheme.colorScheme.outlineVariant,
    hapticsEnabled: Boolean = true,
    glassSource: GlassSourceState? = null,
) {
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current

    val graphics = LocalGraphicsProfile.current
    val barShape = RoundedCornerShape(32.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .then(
                if (glassSource != null) {
                    Modifier
                        .clip(barShape)
                        .liquidGlass(
                            source = glassSource,
                            cornerRadius = 32.dp,
                            tint = Color.White.copy(alpha = if (containerColor.luminance() > 0.5f) 0.46f else 0.14f),
                            blurRadius = 14.dp,
                        )
                } else {
                    Modifier
                        .clip(barShape)
                        .background(containerColor.copy(alpha = minOf(containerColor.alpha, graphics.glassAlpha)))
                        .border(0.8.dp, dividerColor, barShape)
                },
            ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 6.dp),
            ) {
                val slot = maxWidth / items.size
                val pillX by animateDpAsState(
                    targetValue = slot * selectedIndex,
                    animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.68f, stiffness = 380f),
                    label = "tabPill",
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(pillX.roundToPx(), 0) }
                        .width(slot)
                        .fillMaxHeight()
                        .padding(vertical = 6.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(accentColor.copy(alpha = 0.18f)),
                )
                Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                items.forEachIndexed { idx, item ->
                    val active = idx == selectedIndex
                    val iconScaleState = animateFloatAsState(
                        targetValue = if (active) 1.16f else 1.0f,
                        animationSpec = if (reduceMotion) tween(0) else spring(dampingRatio = 0.42f, stiffness = 420f),
                        label = "tabScale$idx",
                    )
                    val tint by animateColorAsState(
                        targetValue = if (active) accentColor else unselectedColor,
                        animationSpec = HdMotion.standardTween(reduceMotion, HdMotion.QuickMs),
                        label = "tabTint$idx",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .pressScale(0.92f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                if (idx != selectedIndex && hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelect(idx)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                item.icon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer {
                                        val s = iconScaleState.value
                                        scaleX = s
                                        scaleY = s
                                    },
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = item.label,
                            color = tint,
                            fontSize = 10.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
            }
        }
    }
}

/** Rich colorful rounded action tile used in the Home Quick Menu sheet (replaces raw stock DropdownMenu). */
@Composable
fun ColorfulActionTile(
    icon: ImageVector,
    label: String,
    badgeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .pressScale(0.92f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(badgeColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = badgeColor, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Animated radial half-screen double-tap seek ripple with 3 sequential chevrons (<< / >>).
 * 100% original Compose animation replacing proprietary Lottie assets.
 */
@Composable
fun SeekRippleOverlay(
    triggerId: Int,
    isForward: Boolean,
    label: String,
    modifier: Modifier = Modifier,
) {
    val visible = triggerId > 0
    val inf = rememberInfiniteTransition(label = "chev")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(650, easing = LinearEasing), RepeatMode.Restart),
        label = "chevPhase",
    )
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.85f, animationSpec = tween(220)),
        exit = fadeOut(tween(260)),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.45f)
                .clip(
                    RoundedCornerShape(
                        topStart = if (isForward) 140.dp else 0.dp,
                        bottomStart = if (isForward) 140.dp else 0.dp,
                        topEnd = if (isForward) 0.dp else 140.dp,
                        bottomEnd = if (isForward) 0.dp else 140.dp,
                    )
                )
                .background(Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                    (0..2).forEach { i ->
                        val activeIdx = if (isForward) i else (2 - i)
                        val alpha = ((1f - kotlin.math.abs(phase - activeIdx - 0.5f)).coerceIn(0.25f, 1f))
                        Icon(
                            imageVector = if (isForward) Icons.Rounded.ChevronRight else Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = alpha),
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                Text(label, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Smooth diagonal light sweep overlay when toggling Visual Enhancer (Clarity / HDR). */
@Composable
fun VisualBoostSweepOverlay(triggerId: Int, label: String, modifier: Modifier = Modifier) {
    var progress by remember(triggerId) { mutableFloatStateOf(0f) }
    LaunchedEffect(triggerId) {
        if (triggerId > 0) {
            val steps = 28
            for (i in 0..steps) {
                progress = i.toFloat() / steps
                delay(18L)
            }
            progress = 2f
        }
    }
    if (triggerId > 0 && progress <= 1.0f) {
        Box(modifier = modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val x = -size.width * 0.4f + (size.width * 1.8f) * progress
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color(0x5538BDF8), Color(0x33FFFFFF), Color.Transparent),
                        start = Offset(x - 160f, 0f),
                        end = Offset(x + 160f, size.height * 0.6f),
                    ),
                )
            }
            Surface(
                color = Color(0xCC0A0E18),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Text("$label ON", color = Color(0xFF7DD3FC), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp))
            }
        }
    }
}

/** Custom animated rotating sun icon for brightness gesture gauge. */
@Composable
fun AnimatedBrightnessSunIcon(fraction: Float, tint: Color = Color.White, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier.rotate(fraction * 120f)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val coreR = size.minDimension * 0.22f
        drawCircle(tint, radius = coreR, center = Offset(cx, cy))
        val rayInner = size.minDimension * 0.33f
        val rayOuter = size.minDimension * (0.40f + 0.09f * fraction)
        for (i in 0 until 8) {
            val angle = i * (PI / 4.0)
            drawLine(
                color = tint,
                start = Offset(cx + (cos(angle) * rayInner).toFloat(), cy + (sin(angle) * rayInner).toFloat()),
                end = Offset(cx + (cos(angle) * rayOuter).toFloat(), cy + (sin(angle) * rayOuter).toFloat()),
                strokeWidth = 2f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/** Custom animated speaker wave arcs for volume gesture gauge. */
@Composable
fun AnimatedVolumeWaveIcon(fraction: Float, tint: Color = Color.White, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cone = Path().apply {
            moveTo(w * 0.14f, h * 0.38f)
            lineTo(w * 0.32f, h * 0.38f)
            lineTo(w * 0.52f, h * 0.20f)
            lineTo(w * 0.52f, h * 0.80f)
            lineTo(w * 0.32f, h * 0.62f)
            lineTo(w * 0.14f, h * 0.62f)
            close()
        }
        drawPath(cone, color = tint)
        if (fraction > 0.05f) {
            drawArc(tint, startAngle = -45f, sweepAngle = 90f, useCenter = false, topLeft = Offset(w * 0.44f, h * 0.30f), size = Size(w * 0.24f, h * 0.40f), style = Stroke(width = 2f, cap = StrokeCap.Round))
        }
        if (fraction > 0.50f) {
            drawArc(tint, startAngle = -48f, sweepAngle = 96f, useCenter = false, topLeft = Offset(w * 0.46f, h * 0.18f), size = Size(w * 0.42f, h * 0.64f), style = Stroke(width = 2f, cap = StrokeCap.Round))
        }
    }
}

/** Crisp 420ms original Cinema Blade brand splash reveal overlaid seamlessly on cold start. */
@Composable
fun BrandSplashOverlay(
    visible: Boolean,
    accentColor: Color = Color(0xFF3B82F6),
    isDark: Boolean = true,
    brandIcon: @Composable () -> Unit,
    onFinished: () -> Unit,
) {
    LaunchedEffect(visible) {
        if (visible) {
            delay(420L)
            onFinished()
        }
    }
    var entered by remember { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val logoScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.72f,
        animationSpec = spring(dampingRatio = 0.66f, stiffness = Spring.StiffnessMedium),
        label = "splashLogoScale",
    )
    val logoRot by animateFloatAsState(
        targetValue = if (entered) 0f else -6f,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "splashLogoRot",
    )
    val textAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(240, delayMillis = 90, easing = FastOutSlowInEasing),
        label = "splashTextAlpha",
    )
    val inf = rememberInfiniteTransition(label = "splashPulse")
    val glowAlpha by inf.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow",
    )
    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(260, easing = FastOutSlowInEasing)) + scaleOut(targetScale = 1.06f, animationSpec = tween(260)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isDark) Brush.verticalGradient(listOf(Color(0xFF0A0F1A), Color(0xFF06080E)))
                    else Brush.verticalGradient(listOf(Color(0xFFF8FAFC), Color(0xFFE6ECF5))),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(196.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(accentColor.copy(alpha = glowAlpha), Color.Transparent))),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.graphicsLayer { scaleX = logoScale; scaleY = logoScale; rotationZ = logoRot }) {
                    brandIcon()
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.alpha(textAlpha)) {
                    Text("HD Player", color = if (isDark) Color.White else Color(0xFF0F141E), fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
                    Spacer(Modifier.height(2.dp))
                    Text("CINEMA PLAYBACK ENGINE", color = accentColor.copy(alpha = 0.82f), fontSize = 10.sp, letterSpacing = 2.2.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** Custom dual-arc glowing buffering spinner (replaces stock CircularProgressIndicator). */
@Composable
fun CinemaBufferingArc(
    color: Color = Color.White,
    modifier: Modifier = Modifier.size(44.dp),
) {
    val inf = rememberInfiniteTransition(label = "bufArc")
    val angle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "bufAngle",
    )
    val counter by inf.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "bufCounter",
    )
    Canvas(modifier = modifier) {
        val stroke = 3.2.dp.toPx()
        drawArc(
            color = color.copy(alpha = 0.92f),
            startAngle = angle,
            sweepAngle = 110f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        val inset = size.minDimension * 0.22f
        drawArc(
            color = color.copy(alpha = 0.45f),
            startAngle = counter,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2f, size.height - inset * 2f),
            style = Stroke(width = stroke * 0.75f, cap = StrokeCap.Round),
        )
    }
}

/** Custom Canvas Vinyl Disc graphic with concentric grooves, diagonal gloss sheen, and accent label. */
@Composable
fun VinylDiscArtwork(
    isPlaying: Boolean,
    accentColor: Color,
    centerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier.size(224.dp),
) {
    val spinDeg = if (isPlaying && LocalGraphicsProfile.current.decorativeMotion && !LocalReduceMotion.current) {
        val inf = rememberInfiniteTransition(label = "vinyl")
        val degrees by inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(16_000, easing = LinearEasing), RepeatMode.Restart),
            label = "vinylDeg",
        )
        degrees
    } else {
        0f
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.graphicsLayer { rotationZ = spinDeg },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1F2430), Color(0xFF0A0C12)),
                    center = center,
                    radius = r,
                ),
                radius = r,
                center = center,
            )
            listOf(0.88f, 0.79f, 0.70f, 0.61f).forEach { frac ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.07f),
                    radius = r * frac,
                    center = center,
                    style = Stroke(width = 1.2f),
                )
            }
            drawArc(
                color = Color.White.copy(alpha = 0.11f),
                startAngle = -55f,
                sweepAngle = 42f,
                useCenter = true,
                size = size,
            )
            drawArc(
                color = Color.White.copy(alpha = 0.07f),
                startAngle = 125f,
                sweepAngle = 38f,
                useCenter = true,
                size = size,
            )
            drawCircle(accentColor.copy(alpha = 0.45f), radius = r - 1.5f, center = center, style = Stroke(width = 2.5f))
            drawCircle(accentColor.copy(alpha = 0.25f), radius = r * 0.42f, center = center)
            drawCircle(accentColor.copy(alpha = 0.75f), radius = r * 0.42f, center = center, style = Stroke(width = 2f))
        }
        centerContent()
    }
}
