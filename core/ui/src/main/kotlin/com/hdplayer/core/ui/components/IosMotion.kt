package com.hdplayer.core.ui.components

import androidx.compose.runtime.saveable.rememberSaveable
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.unit.dp
import com.hdplayer.core.ui.theme.LocalGraphicsProfile
import com.hdplayer.core.ui.theme.LocalReduceMotion
import kotlin.math.absoluteValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** iOS touch highlight: a soft grey dim that appears fast and fades out slowly. */
object IosIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = IosIndicationNode(interactionSource)
    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = -1
}

private class IosIndicationNode(private val source: InteractionSource) : Modifier.Node(), DrawModifierNode {
    private val alpha = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            var presses = 0
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> presses++
                    is PressInteraction.Release, is PressInteraction.Cancel -> presses--
                    else -> return@collect
                }
                val down = presses > 0
                launch { alpha.animateTo(if (down) 0.16f else 0f, tween(if (down) 60 else 280)) }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (alpha.value > 0f) drawRect(Color.Gray, alpha = alpha.value)
    }
}

/** When a list first appeared; rows created later (by scrolling) do not animate. */
class Entrance(val startMs: Long)

@Composable
fun rememberEntrance(key: Any? = Unit): Entrance {
    // Saved, so a tab that is rebuilt after swiping away does not replay its entrance.
    val startMs = rememberSaveable(key) { SystemClock.uptimeMillis() }
    return remember(startMs) { Entrance(startMs) }
}

/** Staggered spring rise-and-fade for the first rows of a screen. */
fun Modifier.iosEntrance(entrance: Entrance, index: Int): Modifier = composed {
    val enabled = LocalGraphicsProfile.current.decorativeMotion && !LocalReduceMotion.current
    val play = remember { enabled && index < 12 && SystemClock.uptimeMillis() - entrance.startMs < 500L }
    // Rows that do not animate get no layer at all.
    if (!play) return@composed Modifier
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 35L)
        progress.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 260f))
    }
    graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        translationY = (1f - progress.value) * 36.dp.toPx()
    }
}

/** Pages shrink slightly while being swiped, giving the pager some depth. */
fun Modifier.pagerDepth(state: PagerState, page: Int): Modifier = composed {
    if (!LocalGraphicsProfile.current.decorativeMotion || LocalReduceMotion.current) {
        Modifier
    } else {
        graphicsLayer {
            val offset = ((state.currentPage - page) + state.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
            val scale = 1f - 0.08f * offset
            scaleX = scale
            scaleY = scale
        }
    }
}
