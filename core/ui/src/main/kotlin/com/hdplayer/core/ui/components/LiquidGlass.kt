package com.hdplayer.core.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * Liquid Glass for Compose.
 *
 * Idea (blurred backdrop + lens-like refraction at a curved bevel + chromatic dispersion + specular rim)
 * is inspired by zakisheriff/Liquid-Glass (MIT, web/React). This is an independent Android implementation:
 *  - the content behind the glass is recorded into a GraphicsLayer (glassSource),
 *  - each glass surface re-draws just its own area of that layer with a RenderEffect (blur, plus an AGSL
 *    refraction shader on Android 13+),
 *  - then a tint and a gradient rim highlight are drawn on top.
 * Android 12 gets blur only, older versions get a plain translucent surface.
 */

/** Holds the recorded content that glass surfaces look through. */
class GlassSourceState internal constructor(internal val layer: GraphicsLayer) {
    internal var origin by mutableStateOf(Offset.Zero)
    internal var size = IntSize.Zero

    /** Pre-blurred snapshot of what is behind the glass, and where it sits in the window. */
    internal var backdrop by mutableStateOf<ImageBitmap?>(null)
    internal var backdropOffset by mutableStateOf(IntOffset.Zero)
    internal var backdropSize by mutableStateOf(IntSize.Zero)

    /** Fill used until the first snapshot arrives (null = tinted fallback). */
    var fallback: Color? = null

    /** True for the video: areas outside the frame are filled with the stretched frame, not black. */
    var ambient = false
}

private val Vibrancy = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.7f) })

/** Full-window soft copy of the video, drawn behind the video so the side bars are never plain black. */
@Composable
fun AmbientVideoFill(state: GlassSourceState, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val img = state.backdrop ?: return@Canvas
        val k = max(size.width / img.width, size.height / img.height)
        val w = (img.width * k).roundToInt()
        val h = (img.height * k).roundToInt()
        drawImage(
            image = img,
            dstOffset = IntOffset((size.width.roundToInt() - w) / 2, (size.height.roundToInt() - h) / 2),
            dstSize = IntSize(w, h),
            colorFilter = Vibrancy,
            filterQuality = FilterQuality.Low,
        )
        drawRect(Color.Black.copy(alpha = 0.45f))
    }
}

private const val DOWNSCALE = 8

/** Three box-blur passes over a small ARGB bitmap, in place. Cheap enough to run per snapshot. */
private fun Bitmap.blurInPlace(radius: Int = 3) {
    val w = width
    val h = height
    var src = IntArray(w * h)
    var dst = IntArray(w * h)
    getPixels(src, 0, w, 0, 0, w, h)
    fun pass(lines: Int, len: Int, lineStep: Int, step: Int) {
        for (l in 0 until lines) {
            val base = l * lineStep
            var r = 0
            var g = 0
            var b = 0
            for (i in -radius..radius) {
                val c = src[base + i.coerceIn(0, len - 1) * step]
                r += (c shr 16) and 0xFF
                g += (c shr 8) and 0xFF
                b += c and 0xFF
            }
            val n = radius * 2 + 1
            for (i in 0 until len) {
                dst[base + i * step] = (0xFF shl 24) or ((r / n) shl 16) or ((g / n) shl 8) or (b / n)
                val add = src[base + (i + radius + 1).coerceAtMost(len - 1) * step]
                val drop = src[base + (i - radius).coerceAtLeast(0) * step]
                r += ((add shr 16) and 0xFF) - ((drop shr 16) and 0xFF)
                g += ((add shr 8) and 0xFF) - ((drop shr 8) and 0xFF)
                b += (add and 0xFF) - (drop and 0xFF)
            }
        }
        val t = src
        src = dst
        dst = t
    }
    repeat(3) {
        pass(h, w, w, 1)
        pass(w, h, 1, w)
    }
    setPixels(src, 0, w, 0, 0, w, h)
}

/**
 * Feeds [state] with blurred snapshots of the video view. Works with SurfaceView (PixelCopy) and TextureView,
 * so it covers hardware and FFmpeg decoding on every supported Android version.
 */
@Composable
fun VideoBackdropSampler(view: View?, state: GlassSourceState, active: Boolean) {
    LaunchedEffect(view, state, active) {
        if (view == null || !active) return@LaunchedEffect
        val handler = Handler(Looper.getMainLooper())
        while (true) {
            val w = view.width
            val h = view.height
            if (w > 0 && h > 0) {
                val bmp = Bitmap.createBitmap(max(w / DOWNSCALE, 1), max(h / DOWNSCALE, 1), Bitmap.Config.ARGB_8888)
                val ok = when {
                    view is TextureView -> view.isAvailable && runCatching { view.getBitmap(bmp) }.isSuccess
                    view is SurfaceView && view.holder.surface.isValid -> suspendCancellableCoroutine { cont ->
                        runCatching {
                            PixelCopy.request(view, bmp, { result -> cont.resume(result == PixelCopy.SUCCESS) }, handler)
                        }.onFailure { cont.resume(false) }
                    }
                    else -> false
                }
                if (ok) {
                    withContext(Dispatchers.Default) { bmp.blurInPlace() }
                    val loc = IntArray(2)
                    view.getLocationInWindow(loc)
                    state.backdropOffset = IntOffset(loc[0], loc[1])
                    state.backdropSize = IntSize(w, h)
                    state.backdrop = bmp.asImageBitmap()
                }
            }
            delay(80L)
        }
    }
}

/** Feeds [state] with blurred snapshots of the content marked with [glassSource] (lists behind the tab bar). */
@Composable
fun ContentBackdropSampler(state: GlassSourceState, background: Color) {
    LaunchedEffect(state, background) {
        var last: Bitmap? = null
        while (true) {
            val size = state.size
            if (size.width >= DOWNSCALE && size.height >= DOWNSCALE) {
                runCatching {
                    val full = state.layer.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
                    withContext(Dispatchers.Default) {
                        val out = Bitmap.createBitmap(size.width / DOWNSCALE, size.height / DOWNSCALE, Bitmap.Config.ARGB_8888)
                        val canvas = android.graphics.Canvas(out)
                        canvas.drawColor(background.toArgb())
                        canvas.drawBitmap(full, null, android.graphics.Rect(0, 0, out.width, out.height), Paint(Paint.FILTER_BITMAP_FLAG))
                        full.recycle()
                        out.blurInPlace()
                        out
                    }
                }.getOrNull()?.let { bmp ->
                    state.backdropOffset = IntOffset(state.origin.x.roundToInt(), state.origin.y.roundToInt())
                    state.backdropSize = size
                    // Unchanged content: keep the old image so the bar is not redrawn.
                    if (last?.sameAs(bmp) != true) {
                        last = bmp
                        state.backdrop = bmp.asImageBitmap()
                    }
                }
            }
            delay(150L)
        }
    }
}

private fun Context.findActivity(): Activity? =
    generateSequence(this) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()

/**
 * Frosted backdrop for surfaces living in their own window (menus, sheets, side panel, dialogs) on phones where
 * the system's cross-window blur is off: copies the activity window (plus the video, if any) and blurs it.
 */
@Composable
fun Modifier.frostedBackdrop(enabled: Boolean, tint: Color): Modifier {
    if (!enabled || Build.VERSION.SDK_INT < 26) return this
    val window = LocalContext.current.findActivity()?.window ?: return this
    val view = LocalView.current
    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    var imageRect by remember { mutableStateOf(android.graphics.Rect()) }
    var origin by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(window) {
        val handler = Handler(Looper.getMainLooper())
        while (true) {
            val decor = window.decorView
            val w = decor.width
            val h = decor.height
            if (w >= DOWNSCALE && h >= DOWNSCALE) {
                val shot = Bitmap.createBitmap(w / DOWNSCALE, h / DOWNSCALE, Bitmap.Config.ARGB_8888)
                val ok = suspendCancellableCoroutine { cont ->
                    runCatching {
                        PixelCopy.request(window, shot, { r -> cont.resume(r == PixelCopy.SUCCESS) }, handler)
                    }.onFailure { cont.resume(false) }
                }
                if (ok) {
                    val loc = IntArray(2)
                    decor.getLocationOnScreen(loc)
                    val video = PlayerGlass.source
                    val frame = video?.backdrop
                    val out = Bitmap.createBitmap(shot.width, shot.height, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(out)
                    canvas.drawColor(android.graphics.Color.BLACK)
                    // The window copy has a transparent hole where a SurfaceView sits: put the video frame there.
                    if (video != null && frame != null) {
                        val left = video.backdropOffset.x / DOWNSCALE
                        val top = video.backdropOffset.y / DOWNSCALE
                        val dst = android.graphics.Rect(
                            left, top,
                            left + video.backdropSize.width / DOWNSCALE,
                            top + video.backdropSize.height / DOWNSCALE,
                        )
                        canvas.drawBitmap(frame.asAndroidBitmap(), null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                    }
                    canvas.drawBitmap(shot, 0f, 0f, null)
                    withContext(Dispatchers.Default) { out.blurInPlace() }
                    imageRect = android.graphics.Rect(loc[0], loc[1], loc[0] + w, loc[1] + h)
                    image = out.asImageBitmap()
                }
            }
            delay(200L)
        }
    }

    return this
        .onGloballyPositioned {
            val loc = IntArray(2)
            view.getLocationOnScreen(loc)
            origin = it.positionInWindow() + Offset(loc[0].toFloat(), loc[1].toFloat())
        }
        .drawWithContent {
            image?.let { img ->
                clipRect {
                    drawImage(
                        image = img,
                        dstOffset = IntOffset(imageRect.left - origin.x.roundToInt(), imageRect.top - origin.y.roundToInt()),
                        dstSize = IntSize(imageRect.width(), imageRect.height()),
                        filterQuality = FilterQuality.Low,
                    )
                    drawRect(tint)
                }
            }
            drawContent()
        }
}

@Composable
fun rememberGlassSource(): GlassSourceState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassSourceState(layer) }
}

/** Marks the content that should show through (blurred/refracted) behind glass surfaces. */
fun Modifier.glassSource(state: GlassSourceState): Modifier = this
    .onGloballyPositioned { state.origin = it.positionInWindow() }
    .drawWithContent {
        val size = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt())
        state.size = size
        state.layer.record(this, layoutDirection, size) {
            this@drawWithContent.drawContent()
        }
        drawLayer(state.layer)
    }

/** The video's glass source while the player is on screen (null = glass controls off). */
object PlayerGlass {
    var source by mutableStateOf<GlassSourceState?>(null)
}

/** Extra space lists on the home screen reserve so their last items can scroll out from under the glass bar. */
object GlassInsets {
    var bottom by mutableStateOf(0.dp)
}

@Composable
fun withBarInset(base: PaddingValues): PaddingValues {
    val ld = LocalLayoutDirection.current
    return PaddingValues.Absolute(
        left = base.calculateLeftPadding(ld),
        top = base.calculateTopPadding(),
        right = base.calculateRightPadding(ld),
        bottom = base.calculateBottomPadding() + GlassInsets.bottom,
    )
}

private class GlassEffectCache {
    var key: Long = Long.MIN_VALUE
    var effect: androidx.compose.ui.graphics.RenderEffect? = null
}

/**
 * Glass surface: blurred + refracted view of [source], a tint and a rim highlight.
 * [refraction] 0 disables the lens shader (blur only). [cornerRadius] must match the surface's rounded shape.
 */
@Composable
fun Modifier.liquidGlass(
    source: GlassSourceState?,
    cornerRadius: Dp,
    tint: Color,
    blurRadius: Dp = 12.dp,
    refraction: Float = 1f,
    rimColor: Color = Color.White,
): Modifier {
    val glassLayer = rememberGraphicsLayer()
    val cache = remember { GlassEffectCache() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    val blurPx = with(density) { blurRadius.toPx() }
    val radiusPx = with(density) { cornerRadius.toPx() }
    val shader = remember {
        if (Build.VERSION.SDK_INT >= 33) GlassShaderApi33.createShader() else null
    }

    return this
        .onGloballyPositioned { origin = it.positionInWindow() }
        .drawWithContent {
            val w = size.width
            val h = size.height
            val r = min(radiusPx, min(w, h) / 2f)
            val path = Path().apply { addRoundRect(RoundRect(0f, 0f, w, h, CornerRadius(r, r))) }
            val snapshot = source?.backdrop
            val fallback = if (snapshot == null) source?.fallback else null
            val canBlur = source != null && (snapshot != null || (source.fallback == null && Build.VERSION.SDK_INT >= 31))

            if (snapshot != null && source != null) {
                val rel = source.backdropOffset
                val dst = IntOffset(rel.x - origin.x.roundToInt(), rel.y - origin.y.roundToInt())
                clipPath(path) {
                    val area = source.backdropSize
                    if (source.ambient) {
                        // Stretch the frame well past its edges so glass over the side bars still has colour.
                        drawImage(
                            image = snapshot,
                            dstOffset = IntOffset(dst.x - area.width / 2, dst.y - area.height / 2),
                            dstSize = IntSize(area.width * 2, area.height * 2),
                            colorFilter = Vibrancy,
                            filterQuality = FilterQuality.Low,
                        )
                    } else {
                        drawRect(Color.Black)
                    }
                    drawImage(
                        image = snapshot,
                        dstOffset = dst,
                        dstSize = area,
                        colorFilter = Vibrancy,
                        filterQuality = FilterQuality.Low,
                    )
                    // Lens: a magnified copy in a ring along the edge, like light bending in thick glass.
                    val edge = min(8.dp.toPx(), min(w, h) / 4f)
                    val inner = Path().apply {
                        addRoundRect(RoundRect(edge, edge, w - edge, h - edge, CornerRadius(max(r - edge, 0f))))
                    }
                    clipPath(inner, clipOp = ClipOp.Difference) {
                        scale(1.14f, pivot = Offset(w / 2f, h / 2f)) {
                            drawImage(
                                image = snapshot,
                                dstOffset = dst,
                                dstSize = area,
                                colorFilter = Vibrancy,
                                filterQuality = FilterQuality.Low,
                            )
                        }
                        drawRect(Color.White.copy(alpha = 0.10f))
                    }
                }
            } else if (canBlur && source != null) {
                val pad = (blurPx * 2f).roundToInt().coerceAtLeast(2)
                val layerSize = IntSize(w.roundToInt() + 2 * pad, h.roundToInt() + 2 * pad)
                val rel = origin - source.origin

                val bevel = min(w, h) * 0.34f
                val strength = min(w, h) * 0.30f * refraction
                val key = ((layerSize.width.toLong() * 31 + layerSize.height) * 31 + (blurPx * 10).toLong()) * 31 +
                    (strength * 10).toLong() * 31 + (r * 10).toLong()
                if (cache.key != key) {
                    cache.key = key
                    cache.effect = if (Build.VERSION.SDK_INT >= 33 && shader != null && refraction > 0f) {
                        GlassShaderApi33.createEffect(shader, w, h, pad.toFloat(), r, bevel, strength, blurPx)
                    } else if (Build.VERSION.SDK_INT >= 31) {
                        Api31.blurEffect(blurPx)
                    } else {
                        null
                    }
                }
                glassLayer.renderEffect = cache.effect
                glassLayer.record(this, layoutDirection, layerSize) {
                    translate(left = pad - rel.x, top = pad - rel.y) {
                        drawLayer(source.layer)
                    }
                }
                clipPath(path) {
                    translate(left = -pad.toFloat(), top = -pad.toFloat()) {
                        drawLayer(glassLayer)
                    }
                }
            }

            // tint (stronger when we could not blur the backdrop, so text stays legible)
            when {
                fallback != null -> drawPath(path, color = fallback)
                canBlur -> drawPath(path, color = tint)
                else -> drawPath(path, color = tint.copy(alpha = max(tint.alpha, 0.82f)))
            }

            drawContent()

            // soft inner sheen + specular rim (bright top-left, dim bottom-right), like iOS glass edges
            val rim = Brush.linearGradient(
                0f to rimColor.copy(alpha = 0.70f),
                0.35f to rimColor.copy(alpha = 0.10f),
                0.65f to rimColor.copy(alpha = 0.06f),
                1f to rimColor.copy(alpha = 0.40f),
                start = Offset(0f, 0f),
                end = Offset(w, h),
            )
            drawPath(path, brush = rim, style = Stroke(width = 1.2.dp.toPx()))
        }
}

@RequiresApi(31)
private object Api31 {
    fun blurEffect(px: Float): androidx.compose.ui.graphics.RenderEffect =
        AndroidRenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP).asComposeRenderEffect()
}

@RequiresApi(33)
private object GlassShaderApi33 {
    // Convex-lens refraction near the rounded-rect edge with a little chromatic dispersion.
    private const val AGSL = """
        uniform shader content;
        uniform float2 size;
        uniform float pad;
        uniform float radius;
        uniform float bevel;
        uniform float strength;

        float sdRoundBox(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + float2(r);
            return min(max(q.x, q.y), 0.0) + length(max(q, float2(0.0))) - r;
        }

        half4 main(float2 fragCoord) {
            float2 center = float2(pad) + size * 0.5;
            float2 p = fragCoord - center;
            float2 hb = size * 0.5;
            float d = sdRoundBox(p, hb, radius);
            float depth = -d;
            if (depth <= 0.0 || depth >= bevel) {
                return content.eval(fragCoord);
            }
            float e = 1.0;
            float2 g = float2(
                sdRoundBox(p + float2(e, 0.0), hb, radius) - sdRoundBox(p - float2(e, 0.0), hb, radius),
                sdRoundBox(p + float2(0.0, e), hb, radius) - sdRoundBox(p - float2(0.0, e), hb, radius)
            );
            float2 n = g / (length(g) + 0.00001);
            float t = 1.0 - depth / bevel;
            float bend = strength * t * t;
            float2 off = -n * bend;
            half4 c1 = content.eval(fragCoord + off);
            half4 c2 = content.eval(fragCoord + off * 1.10);
            half4 c3 = content.eval(fragCoord + off * 1.22);
            return half4(c1.r, c2.g, c3.b, max(c1.a, max(c2.a, c3.a)));
        }
    """

    fun createShader(): RuntimeShader = RuntimeShader(AGSL)

    fun createEffect(
        shader: RuntimeShader,
        w: Float,
        h: Float,
        pad: Float,
        radius: Float,
        bevel: Float,
        strength: Float,
        blurPx: Float,
    ): androidx.compose.ui.graphics.RenderEffect {
        shader.setFloatUniform("size", w, h)
        shader.setFloatUniform("pad", pad)
        shader.setFloatUniform("radius", radius)
        shader.setFloatUniform("bevel", bevel)
        shader.setFloatUniform("strength", strength)
        val refract = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
        val blur = AndroidRenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
        // inner (refraction) runs first, then the light blur
        return AndroidRenderEffect.createChainEffect(blur, refract).asComposeRenderEffect()
    }
}
