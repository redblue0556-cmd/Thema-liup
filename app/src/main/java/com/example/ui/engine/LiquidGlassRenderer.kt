package com.example.ui.engine

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Hardware-accelerated Clear Liquid Glass & Water-Bubble visual engine.
 *
 * Uses AGSL [RuntimeShader] on API 33+ (wrapped in safe fallback catches for all OEM GPUs)
 * paired with a physically inspired convex glass meniscus, caustic light-bounce, and
 * prismatic crystal rim on API 26-32.
 *
 * Battery Optimization: [rememberLifecycleAwareShaderTime] defaults to static crystal rendering
 * (0% idle GPU/CPU drain) and completely halts frame loops when backgrounded or screen-off.
 */
object LiquidGlassRenderer {

    const val ANIME_BACKDROP_AGSL = """
        uniform float2 uResolution;
        uniform float uTime;
        uniform float4 uColorTop;
        uniform float4 uColorMid;
        uniform float4 uColorHorizon;
        uniform float4 uAccentColor;

        float hash21(float2 p) {
            p = fract(p * float2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        float noise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            f = f * f * (3.0 - 2.0 * f);
            float a = hash21(i);
            float b = hash21(i + float2(1.0, 0.0));
            float c = hash21(i + float2(0.0, 1.0));
            float d = hash21(i + float2(1.0, 1.0));
            return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
        }

        half4 main(float2 fragCoord) {
            float2 res = max(uResolution, float2(1.0, 1.0));
            float2 uv = fragCoord / res;
            float aspect = res.x / res.y;
            float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.5);

            float3 sky = mix(uColorTop.rgb, uColorMid.rgb, smoothstep(0.0, 0.55, uv.y));
            sky = mix(sky, uColorHorizon.rgb, smoothstep(0.48, 1.0, uv.y));

            float2 moonPos = float2(0.24 * aspect, -0.22);
            float moonDist = length(p - moonPos);
            float halo = exp(-moonDist * 3.8) * 0.42;
            float coreMoon = smoothstep(0.095, 0.088, moonDist);
            float crescentCut = smoothstep(0.085, 0.075, length(p - (moonPos + float2(0.032, -0.022))));
            float crescent = clamp(coreMoon - crescentCut * 0.92, 0.0, 1.0);

            sky += uAccentColor.rgb * halo;
            sky = mix(sky, float3(0.96, 0.98, 1.0), crescent * 0.92);

            float clouds = noise(float2(uv.x * 2.6 + uTime * 0.015, uv.y * 4.5));
            float cloudBand = smoothstep(0.42, 0.85, clouds) * smoothstep(0.15, 0.55, uv.y) * (1.0 - smoothstep(0.65, 0.98, uv.y));
            sky += mix(uColorHorizon.rgb, uAccentColor.rgb, 0.35) * cloudBand * 0.28;

            return half4(clamp(sky, 0.0, 1.0), 1.0);
        }
    """

    /**
     * Clear crystal water-bubble AGSL shader:
     * Computes transparent core, convex top specular meniscus, lower caustic bounce,
     * and chromatic prism edge refraction.
     */
    const val LIQUID_GLASS_SURFACE_AGSL = """
        uniform float2 uResolution;
        uniform float uTime;
        uniform float uRefraction;
        uniform float4 uAccentColor;

        half4 main(float2 fragCoord) {
            float2 res = max(uResolution, float2(1.0, 1.0));
            float2 uv = fragCoord / res;

            // Soft optical wave ripple across crystal surface
            float wave = sin(uv.x * 4.8 + uTime * 0.4 + cos(uv.y * 3.5 - uTime * 0.25));
            float caustic = (wave * 0.5 + 0.5) * 0.06 * uRefraction;

            // Convex top-left water-bubble meniscus highlight
            float topCurve = exp(-pow((uv.x - 0.38) * 1.45, 2.0)) * smoothstep(0.42, 0.0, uv.y);
            float topSheen = topCurve * 0.34 * uRefraction;

            // Bottom internal light bounce (water droplet refraction)
            float bottomBounce = exp(-pow((uv.x - 0.55) * 1.6, 2.0)) * smoothstep(0.65, 1.0, uv.y) * 0.20 * uRefraction;

            // Edge Fresnel luminance
            float2 edge = min(uv, 1.0 - uv);
            float rimDist = min(edge.x, edge.y);
            float rim = smoothstep(0.12, 0.0, rimDist) * 0.24 * uRefraction;

            float3 crystal = float3(0.94, 0.98, 1.0) * (topSheen + rim * 0.65 + caustic);
            crystal += uAccentColor.rgb * (bottomBounce + rim * 0.45);
            // Subtle cool shadow tint solely to keep white glyphs legible over bright skies
            float3 coreShade = float3(0.05, 0.09, 0.16);
            float3 finalColor = mix(coreShade, crystal, clamp(topSheen + bottomBounce + rim + 0.48, 0.0, 1.0));

            float alpha = clamp(0.14 + topSheen * 0.72 + bottomBounce * 0.55 + rim * 0.50, 0.12, 0.52);
            return half4(clamp(finalColor, 0.0, 1.0), alpha);
        }
    """

    @Composable
    fun rememberLifecycleAwareShaderTime(
        isRenderingActive: Boolean,
        animateShaders: Boolean
    ): State<Float> {
        val shaderTime = remember { mutableFloatStateOf(0f) }

        LaunchedEffect(isRenderingActive, animateShaders) {
            if (!isRenderingActive || !animateShaders) {
                return@LaunchedEffect
            }
            var lastNanos = 0L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (lastNanos != 0L) {
                        val deltaSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        shaderTime.floatValue = (shaderTime.floatValue + deltaSec) % 3600f
                    }
                    lastNanos = frameNanos
                }
            }
        }
        return shaderTime
    }

    fun tryCreateBackdropShader(): RuntimeShader? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        return runCatching { RuntimeShader(ANIME_BACKDROP_AGSL) }.getOrNull()
    }

    fun tryCreateGlassSurfaceShader(): RuntimeShader? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        return runCatching { RuntimeShader(LIQUID_GLASS_SURFACE_AGSL) }.getOrNull()
    }
}

/**
 * Crystal-clear Water-Bubble / Liquid Glass container.
 * Renders a transparent refractive glass lens with convex top meniscus reflection,
 * bottom internal bounce caustic, delicate micro-bubble specular dots, and a
 * multi-stop prismatic glass border.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    accentColor: Color = Color(0xFFA8E6FF),
    refractionIntensity: Float = 0.88f,
    shaderTime: Float = 0f,
    borderWidth: Dp = 1.2.dp,
    showBubbles: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val rimBrush = remember(accentColor, refractionIntensity) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.82f * refractionIntensity).coerceIn(0.25f, 0.92f)),
                accentColor.copy(alpha = (0.48f * refractionIntensity).coerceIn(0.15f, 0.65f)),
                Color(0x55FFD6EE).copy(alpha = (0.28f * refractionIntensity).coerceIn(0.08f, 0.40f)),
                Color.White.copy(alpha = (0.42f * refractionIntensity).coerceIn(0.14f, 0.55f))
            )
        )
    }

    val surfaceShader = remember { LiquidGlassRenderer.tryCreateGlassSurfaceShader() }

    val glassBackgroundModifier = Modifier.drawBehind {
        if (size.width <= 1f || size.height <= 1f) return@drawBehind

        var drewAgsl = false
        if (surfaceShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            drewAgsl = runCatching {
                surfaceShader.setFloatUniform("uResolution", size.width, size.height)
                surfaceShader.setFloatUniform("uTime", shaderTime)
                surfaceShader.setFloatUniform("uRefraction", refractionIntensity)
                surfaceShader.setFloatUniform(
                    "uAccentColor",
                    accentColor.red,
                    accentColor.green,
                    accentColor.blue,
                    accentColor.alpha
                )
                drawRect(brush = ShaderBrush(surfaceShader))
                true
            }.getOrDefault(false)
        }

        if (!drewAgsl) {
            // Clear transparent glass base (lets wallpaper shine through cleanly)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.22f * refractionIntensity),
                        Color(0xFF0E1B2E).copy(alpha = 0.16f),
                        accentColor.copy(alpha = 0.14f * refractionIntensity)
                    )
                )
            )
        }

        // Convex top meniscus gloss reflection (water-lens sheen)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.34f * refractionIntensity),
                    Color.White.copy(alpha = 0.06f * refractionIntensity),
                    Color.Transparent
                ),
                startY = 0f,
                endY = size.height * 0.48f
            ),
            topLeft = Offset(size.width * 0.03f, 2f),
            size = Size(size.width * 0.94f, size.height * 0.45f),
            cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx())
        )

        // Bottom internal caustic glow (physics of light passing through clear glass/water)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.22f * refractionIntensity),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.62f, size.height * 0.95f),
                radius = maxOf(size.width, size.height) * 0.65f
            )
        )

        // Subtle refractive water-bubble accents near upper-right edge
        if (showBubbles && size.width > 80.dp.toPx()) {
            val b1 = Offset(size.width * 0.88f, size.height * 0.24f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.45f * refractionIntensity),
                        accentColor.copy(alpha = 0.16f * refractionIntensity),
                        Color.Transparent
                    ),
                    center = b1,
                    radius = 10.dp.toPx()
                ),
                radius = 10.dp.toPx(),
                center = b1
            )
            val b2 = Offset(size.width * 0.82f, size.height * 0.18f)
            drawCircle(
                color = Color.White.copy(alpha = 0.42f * refractionIntensity),
                radius = 3.5.dp.toPx(),
                center = b2
            )
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .then(glassBackgroundModifier)
            .border(width = borderWidth, brush = rimBrush, shape = shape),
        content = content
    )
}

/**
 * Clear frosted crystal pill modifier for small badges and quick controls.
 */
fun Modifier.frostedPillSurface(
    shape: Shape = RoundedCornerShape(50),
    fillColor: Color = Color(0x28FFFFFF),
    rimColor: Color = Color(0x78FFFFFF)
): Modifier = this
    .clip(shape)
    .background(fillColor)
    .border(width = 0.9.dp, color = rimColor, shape = shape)
