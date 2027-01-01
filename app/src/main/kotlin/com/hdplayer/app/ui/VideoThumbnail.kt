package com.hdplayer.app.ui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.hdplayer.core.ui.theme.LocalReduceMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// A few decodes at a time: dozens in parallel during a fling starve the UI thread.
@OptIn(ExperimentalCoroutinesApi::class)
private val thumbDispatcher = Dispatchers.IO.limitedParallelism(3)

private val thumbCache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
}

/**
 * Fast, reliable video thumbnail:
 * 1) Android's own MediaStore thumbnail (API 29+, hardware-cached by the system, no per-frame decode)
 * 2) falls back to Coil's video-frame decoder when the system cannot provide one.
 * No infinite animations per item, so long lists scroll smoothly.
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

    BoxWithConstraints(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        val widthPx = with(density) { maxWidth.roundToPx() }.coerceIn(96, 960)
        val heightPx = with(density) { maxHeight.roundToPx() }.coerceIn(54, 540)
        val key = "$uriString@${widthPx / 64}x${heightPx / 64}"

        val cached = thumbCache.get(key)
        var bitmap by remember(key) { mutableStateOf(cached) }
        // 0 = loading, 1 = system thumbnail, 2 = use Coil fallback
        var mode by remember(key) { mutableIntStateOf(if (cached != null) 1 else 0) }

        LaunchedEffect(key) {
            if (bitmap != null) return@LaunchedEffect
            val loaded = withContext(thumbDispatcher) {
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ctx.contentResolver.loadThumbnail(Uri.parse(uriString), Size(widthPx, heightPx), null)
                    } else null
                }.getOrNull()
            }
            if (loaded != null) {
                thumbCache.put(key, loaded)
                bitmap = loaded
                mode = 1
            } else {
                mode = 2
            }
        }

        val bmp = bitmap
        if (bmp != null) {
            var shown by remember(key) { mutableStateOf(cached != null) }
            LaunchedEffect(bmp) { shown = true }
            val a by animateFloatAsState(
                targetValue = if (shown) 1f else 0f,
                animationSpec = tween(if (reduceMotion) 0 else 150),
                label = "thumbAlpha",
            )
            val image = remember(bmp) { bmp.asImageBitmap() }
            Image(
                bitmap = image,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = a },
            )
        } else if (mode == 2) {
            val request = remember(uriString, widthPx, heightPx, reduceMotion) {
                ImageRequest.Builder(ctx)
                    .data(Uri.parse(uriString))
                    .size(widthPx, heightPx)
                    .precision(Precision.INEXACT)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .crossfade(if (reduceMotion) 0 else 150)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
