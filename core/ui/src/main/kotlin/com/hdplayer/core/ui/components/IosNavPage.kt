package com.hdplayer.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Opaque page wrapper for iOS-style push/pop navigation.
 * Guarantees pushed destinations never show ghosting/bleed-through from screens beneath.
 */
@Composable
fun IosNavPage(
    modifier: Modifier = Modifier,
    dimBehindFraction: Float = 0f,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        content()
        if (dimBehindFraction > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = dimBehindFraction.coerceIn(0f, 0.35f) }
                    .background(Color.Black),
            )
        }
    }
}
