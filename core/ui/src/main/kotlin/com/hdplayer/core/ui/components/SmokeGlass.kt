package com.hdplayer.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** Light reflection painted on top of glass surfaces. */
val glassSheen: Brush = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.03f), Color.White.copy(alpha = 0.09f)),
)

/** See-through "liquid glass" for small overlays on top of video: tint, sheen and a lit rim. */
fun Modifier.smokeGlass(shape: Shape, tint: Color = Color(0x66262A36)): Modifier = this
    .clip(shape)
    .background(tint)
    .background(glassSheen)
    .border(
        1.dp,
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.6f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.3f))),
        shape,
    )
