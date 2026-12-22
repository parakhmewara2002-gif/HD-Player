package com.hdplayer.app.ui

import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.hdplayer.core.ui.theme.HdMotion
import com.hdplayer.core.ui.theme.LocalReduceMotion

/**
 * Container-sized Coil thumbnail with memory+disk cache, 150ms crossfade,
 * and a subtle shimmer placeholder underneath that fades smoothly into the image.
 */
@Composable
fun ContainerSizedThumbnail(
    uriString: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    showShimmer: Boolean = true,
) {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current

    BoxWithConstraints(modifier = modifier) {
        val widthPx = with(density) { maxWidth.roundToPx() }.coerceIn(64, 1280)
        val heightPx = with(density) { maxHeight.roundToPx() }.coerceIn(64, 720)
        val request = remember(uriString, widthPx, heightPx, reduceMotion) {
            ImageRequest.Builder(ctx)
                .data(Uri.parse(uriString))
                .size(widthPx, heightPx)
                .precision(Precision.INEXACT)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .crossfade(if (reduceMotion) 0 else HdMotion.CrossfadeThumbMs)
                .build()
        }
        if (showShimmer && !reduceMotion) {
            val base = MaterialTheme.colorScheme.surfaceContainerHigh
            val hi = MaterialTheme.colorScheme.surfaceContainerHighest
            val inf = rememberInfiniteTransition(label = "thumbShimmer")
            val shift by inf.animateFloat(
                initialValue = -200f,
                targetValue = 500f,
                animationSpec = infiniteRepeatable(tween(1_200, easing = LinearEasing), RepeatMode.Restart),
                label = "thumbShift",
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(base, hi, base),
                            start = Offset(shift, 0f),
                            end = Offset(shift + 220f, 120f),
                        )
                    ),
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHigh))
        }
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
