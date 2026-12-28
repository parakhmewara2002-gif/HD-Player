package com.hdplayer.core.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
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
            val canBlur = source != null && Build.VERSION.SDK_INT >= 31

            if (canBlur && source != null) {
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
            drawPath(path, color = if (canBlur) tint else tint.copy(alpha = max(tint.alpha, 0.82f)))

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
