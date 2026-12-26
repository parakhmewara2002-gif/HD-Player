package com.hdplayer.core.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import com.hdplayer.core.ui.theme.LocalReduceMotion

/**
 * iOS-style elastic overscroll for the vertical scroller inside this element. It takes the drag the
 * list could not use (so pull-to-refresh, which sits closer to the list, still wins).
 */
fun Modifier.rubberBand(): Modifier = composed {
    if (LocalReduceMotion.current) return@composed Modifier
    var offset by remember { mutableFloatStateOf(0f) }
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val current = offset
                if (source != NestedScrollSource.UserInput || current * available.y >= 0f) return Offset.Zero
                val next = current + available.y
                offset = if (current > 0f) next.coerceAtLeast(0f) else next.coerceAtMost(0f)
                return Offset(0f, offset - current)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
                offset += available.y * 0.35f
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (offset == 0f) return Velocity.Zero
                animate(offset, 0f, animationSpec = spring(dampingRatio = 0.75f, stiffness = 300f)) { value, _ ->
                    offset = value
                }
                return available
            }
        }
    }
    nestedScroll(connection).graphicsLayer { translationY = offset }
}
