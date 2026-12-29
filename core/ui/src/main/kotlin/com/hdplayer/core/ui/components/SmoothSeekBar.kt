package com.hdplayer.core.ui.components

import androidx.compose.foundation.layout.Spacer
import kotlinx.coroutines.delay
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.Image
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

/** Bookmark or timeline pin rendered inside [SmoothSeekBar]. */
@Immutable
data class SeekBarMarker(
    val positionMs: Long,
    val color: Color = Color(0xFFFFEB3B),
)

/**
 * Single unified Canvas seekbar with aligned track, buffered segment, progress fill,
 * A-B loop range, bookmark pins, spring-scaling thumb, magnetic haptic snap, and
 * floating drag time bubble.
 *
 * Designed as a pure leaf composable so per-frame updates never recompose parent video UI.
 */
@Composable
fun SmoothSeekBar(
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long,
    markers: List<SeekBarMarker>,
    abStartMs: Long?,
    abEndMs: Long?,
    accentColor: Color,
    isDragging: Boolean,
    dragTargetMs: Long,
    hapticsEnabled: Boolean,
    onSeekDrag: (Long) -> Unit,
    onSeekCommit: (Long) -> Unit,
    formatTime: (Long) -> String,
    modifier: Modifier = Modifier,
    previewFrame: (suspend (Long) -> ImageBitmap?)? = null,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val horizontalPadPx = with(density) { 12.dp.toPx() }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var bubbleWidthPx by remember { mutableIntStateOf(0) }
    var bubbleHeightPx by remember { mutableIntStateOf(0) }
    var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    val previewBucket = dragTargetMs / 4000L
    LaunchedEffect(isDragging, previewBucket) {
        if (!isDragging) {
            previewBitmap = null
        } else if (previewFrame != null) {
            delay(70)
            previewFrame(previewBucket * 4000L)?.let { previewBitmap = it }
        }
    }
    var lastSnappedMs by remember { mutableLongStateOf(Long.MIN_VALUE) }

    val latestDurationMs by rememberUpdatedState(durationMs)
    val latestMarkers by rememberUpdatedState(markers)
    val latestAbStart by rememberUpdatedState(abStartMs)
    val latestAbEnd by rememberUpdatedState(abEndMs)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestOnSeekDrag by rememberUpdatedState(onSeekDrag)
    val latestOnSeekCommit by rememberUpdatedState(onSeekCommit)

    val safeDur = durationMs.coerceAtLeast(1L)
    val shownPosMs = if (isDragging) dragTargetMs else positionMs
    val progressFrac = if (durationMs > 0L) (shownPosMs.toFloat() / safeDur).coerceIn(0f, 1f) else 0f
    val bufferedFrac = if (durationMs > 0L) (bufferedMs.toFloat() / safeDur).coerceIn(progressFrac, 1f) else 0f

    val trackHeightDp by animateDpAsState(
        targetValue = if (isDragging) 7.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "seekTrackH",
    )
    val thumbRadiusDp by animateDpAsState(
        targetValue = if (isDragging) 10.5.dp else 6.5.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "seekThumbR",
    )
    val haloAlpha by animateFloatAsState(
        targetValue = if (isDragging) 0.34f else 0f,
        animationSpec = tween(160),
        label = "seekHaloA",
    )

    fun mapOffsetToPosition(xPx: Float, enableSnap: Boolean): Long {
        val dur = latestDurationMs
        if (dur <= 0L) return 0L
        val usable = (trackWidthPx - horizontalPadPx * 2f).coerceAtLeast(1f)
        val frac = ((xPx - horizontalPadPx) / usable).coerceIn(0f, 1f)
        val rawMs = (frac * dur).toLong()
        if (!enableSnap) return rawMs

        val snapWindowMs = maxOf((dur * 0.015f).toLong(), 1_500L)
        val candidates = buildList {
            latestAbStart?.let { add(it) }
            latestAbEnd?.let { add(it) }
            latestMarkers.forEach { add(it.positionMs) }
        }
        val nearest = candidates
            .filter { abs(it - rawMs) <= snapWindowMs }
            .minByOrNull { abs(it - rawMs) }

        return if (nearest != null) {
            if (nearest != lastSnappedMs) {
                lastSnappedMs = nearest
                if (latestHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            nearest.coerceIn(0L, dur)
        } else {
            lastSnappedMs = Long.MIN_VALUE
            rawMs
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) },
        contentAlignment = Alignment.CenterStart,
    ) {
        // Floating time bubble above the active thumb while dragging (clamped inside bounds).
        AnimatedVisibility(
            visible = isDragging && durationMs > 0L,
            enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.82f, animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium)),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.88f, animationSpec = tween(120)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset {
                    val usable = (trackWidthPx - horizontalPadPx * 2f).coerceAtLeast(1f)
                    val thumbX = horizontalPadPx + usable * progressFrac
                    val maxX = (trackWidthPx - bubbleWidthPx).coerceAtLeast(0f)
                    val clampedX = (thumbX - bubbleWidthPx / 2f).coerceIn(0f, maxX)
                    IntOffset(clampedX.roundToInt(), (-(bubbleHeightPx + 6.dp.toPx())).roundToInt())
                },
        ) {
            Column(
                modifier = Modifier.onSizeChanged {
                    bubbleWidthPx = it.width
                    bubbleHeightPx = it.height
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                previewBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(112.dp)
                            .height(63.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(0.75.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(10.dp)),
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xE60B0F1A))
                        .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = formatTime(dragTargetMs),
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                    )
                }
            }
        }

        // Single unified Canvas track + buffered + progress + A-B + bookmarks + thumb (48dp touch height).
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val target = mapOffsetToPosition(offset.x, enableSnap = true)
                        latestOnSeekDrag(target)
                        latestOnSeekCommit(target)
                    }
                }
                .pointerInput(Unit) {
                    var currentDragMs = 0L
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            lastSnappedMs = Long.MIN_VALUE
                            currentDragMs = mapOffsetToPosition(offset.x, enableSnap = true)
                            latestOnSeekDrag(currentDragMs)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            currentDragMs = mapOffsetToPosition(change.position.x, enableSnap = true)
                            latestOnSeekDrag(currentDragMs)
                        },
                        onDragEnd = {
                            lastSnappedMs = Long.MIN_VALUE
                            latestOnSeekCommit(currentDragMs)
                        },
                        onDragCancel = {
                            lastSnappedMs = Long.MIN_VALUE
                            latestOnSeekCommit(currentDragMs)
                        },
                    )
                },
        ) {
            val midY = size.height / 2f
            val startX = horizontalPadPx
            val endX = (size.width - horizontalPadPx).coerceAtLeast(startX + 1f)
            val usableW = endX - startX
            val trackH = trackHeightDp.toPx()
            val corner = CornerRadius(trackH / 2f, trackH / 2f)

            // 1. Base translucent rounded track
            drawRoundRect(
                color = PlayerGlass.content.copy(alpha = 0.24f),
                topLeft = Offset(startX, midY - trackH / 2f),
                size = Size(usableW, trackH),
                cornerRadius = corner,
            )

            // 2. Buffered range segment
            if (bufferedFrac > 0f) {
                drawRoundRect(
                    color = PlayerGlass.content.copy(alpha = 0.38f),
                    topLeft = Offset(startX, midY - trackH / 2f),
                    size = Size(usableW * bufferedFrac, trackH),
                    cornerRadius = corner,
                )
            }

            // 3. Active progress fill
            if (progressFrac > 0f) {
                val fillW = (usableW * progressFrac).coerceAtLeast(trackH)
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(startX, midY - trackH / 2f),
                    size = Size(fillW.coerceAtMost(usableW), trackH),
                    cornerRadius = corner,
                )
            }

            // 4. A-B repeat range highlight + crisp endpoint ticks
            if (abStartMs != null && durationMs > 0L) {
                val aFrac = (abStartMs.toFloat() / safeDur).coerceIn(0f, 1f)
                val bFrac = (abEndMs?.toFloat()?.div(safeDur) ?: aFrac).coerceIn(aFrac, 1f)
                val ax = startX + usableW * aFrac
                val bx = startX + usableW * bFrac
                val bandH = (trackH * 1.45f).coerceAtLeast(6.dp.toPx())
                drawRoundRect(
                    color = Color(0xFFFBBF24).copy(alpha = 0.72f),
                    topLeft = Offset(ax, midY - bandH / 2f),
                    size = Size((bx - ax).coerceAtLeast(4.dp.toPx()), bandH),
                    cornerRadius = CornerRadius(bandH / 2f, bandH / 2f),
                )
                drawCircle(color = Color(0xFFFDE68A), radius = 3.2.dp.toPx(), center = Offset(ax, midY))
                if (abEndMs != null) {
                    drawCircle(color = Color(0xFFFDE68A), radius = 3.2.dp.toPx(), center = Offset(bx, midY))
                }
            }

            // 5. Bookmark pins centered cleanly inside the track
            if (durationMs > 0L) {
                markers.forEach { marker ->
                    val mf = (marker.positionMs.toFloat() / safeDur).coerceIn(0f, 1f)
                    val mx = startX + usableW * mf
                    drawCircle(
                        color = Color(0xCC0A0D14),
                        radius = 4.6.dp.toPx(),
                        center = Offset(mx, midY),
                    )
                    drawCircle(
                        color = marker.color,
                        radius = 3.2.dp.toPx(),
                        center = Offset(mx, midY),
                    )
                }
            }

            // 6. Thumb halo + spring-scaled crisp white thumb aligned exactly on track center
            val thumbX = startX + usableW * progressFrac
            val thumbR = thumbRadiusDp.toPx()
            if (haloAlpha > 0.01f) {
                drawCircle(
                    color = accentColor.copy(alpha = haloAlpha),
                    radius = thumbR * 1.85f,
                    center = Offset(thumbX, midY),
                )
            }
            drawCircle(
                color = Color(0x55000000),
                radius = thumbR + 1.dp.toPx(),
                center = Offset(thumbX, midY + 0.8.dp.toPx()),
            )
            drawCircle(
                color = Color.White,
                radius = thumbR,
                center = Offset(thumbX, midY),
            )
        }
    }
}
