package com.hdplayer.core.ui.components

import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.remember
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/** iOS-style alert: rounded panel, centred title and hairline-separated buttons. */
@Composable
fun HdAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    Dialog(onDismissRequest = onDismissRequest) {
        GlassWindowEffect(blurRadius = 24.dp, dim = 0.18f)
        val pop = remember { MutableTransitionState(false).apply { targetState = true } }
        // Without system window blur, blur a copy of the screen (and video) inside the panel instead.
        val frost = !rememberCrossWindowBlurEnabled() && android.os.Build.VERSION.SDK_INT >= 26
        val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
        val frostTint = if (light) Color.White.copy(alpha = 0.72f) else Color(0xFF2A2A32).copy(alpha = 0.62f)
        AnimatedVisibility(
            visibleState = pop,
            enter = scaleIn(spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.86f) + fadeIn(tween(160)),
        ) {
        Surface(
            modifier = modifier.widthIn(max = 320.dp).fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = if (frost) Color.Transparent else glassContainerColor(),
            // A translucent custom colour has no "on" colour; without this the text turns black.
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.35f))),
            ),
        ) {
            Column(Modifier.frostedBackdrop(frost, frostTint).background(glassSheen)) {
                Column(
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (title != null) {
                        ProvideTextStyle(
                            MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
                            title,
                        )
                    }
                    if (text != null) {
                        Box(Modifier.weight(1f, fill = false)) {
                            ProvideTextStyle(MaterialTheme.typography.bodyMedium, text)
                        }
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 48.dp)) {
                    if (dismissButton != null) {
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) { dismissButton() }
                        VerticalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
                    }
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) { confirmButton() }
                }
            }
        }
        }
    }
}
