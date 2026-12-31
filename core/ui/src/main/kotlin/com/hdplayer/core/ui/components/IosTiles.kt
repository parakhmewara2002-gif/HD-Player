package com.hdplayer.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hdplayer.core.ui.theme.HdTheme

/** iOS app-icon style tile: gradient squircle, top gloss edge and a white glyph. */
@Composable
fun IosIconTile(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    contentDescription: String? = null,
) {
    val shape = RoundedCornerShape(percent = 28)
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = size / 12, shape = shape, ambientColor = color, spotColor = color)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.28f), lerp(color, Color.Black, 0.12f))))
            .border(0.8.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent)), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(size * 0.54f))
    }
}

/** Frosted-glass look: translucent fill with a light-catching hairline. No live backdrop blur. */
fun Modifier.iosGlass(shape: Shape, tint: Color = Color.Unspecified): Modifier = composed {
    val dark = HdTheme.colors.isDark
    val base = if (tint == Color.Unspecified) MaterialTheme.colorScheme.surfaceContainerHigh else tint
    val sheen = if (dark) 0.10f else 0.70f
    clip(shape)
        .background(base.copy(alpha = if (dark) 0.55f else 0.65f))
        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = sheen), Color.White.copy(alpha = sheen * 0.2f))))
        .border(
            0.8.dp,
            Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.28f else 0.95f), Color.White.copy(alpha = 0.06f))),
            shape,
        )
}
