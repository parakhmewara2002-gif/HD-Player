package com.hdplayer.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.hdplayer.core.ui.theme.HdTheme

/** Soft colour field behind every screen, so translucent cards and glass have something to pick up. */
@Composable
fun Modifier.hdWallpaper(): Modifier {
    val dark = HdTheme.colors.isDark
    val base = if (dark) Color(0xFF05060A) else Color(0xFFEFF1F8)
    val strength = if (dark) 0.34f else 0.42f
    return drawBehind {
        drawRect(base)
        fun blob(color: Color, x: Float, y: Float, r: Float) {
            val center = Offset(size.width * x, size.height * y)
            val radius = size.maxDimension * r
            drawCircle(
                brush = Brush.radialGradient(listOf(color.copy(alpha = strength), color.copy(alpha = 0f)), center, radius),
                radius = radius,
                center = center,
            )
        }
        blob(Color(0xFF3D8BFF), 0.05f, 0.08f, 0.50f)
        blob(Color(0xFFB66DFF), 1.00f, 0.30f, 0.45f)
        blob(Color(0xFFFF6FA5), 0.10f, 0.68f, 0.42f)
        blob(Color(0xFF2FD3C6), 0.95f, 0.95f, 0.50f)
    }
}
