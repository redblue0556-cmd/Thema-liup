package com.example.ui.engine

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.AnimeBackdropScene
import com.example.ui.theme.GlassRimBright
import com.example.ui.theme.GlassRimCyan
import com.example.ui.theme.GlassRimShadow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hardware-accelerated "Liquid Glass" visual engine powered by Android Graphics Shading Language
 * (AGSL RuntimeShader on API 33+) with automatic Canvas/Brush fallback for API 26-32.
 *
 * Rendering is strictly gated by [isRenderingActive] so GPU/CPU frame scheduling halts completely
 * when the launcher is backgrounded or the screen turns off (Zero Idle Drain).
 */
object LiquidGlassRenderer {

    /**
     * AGSL fragment shader rendering an atmospheric cel-inspired anime sky with volumetric moon
     * halo, drifting aurora cloud bands, and twinkling starfield.
     */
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

        float fbm(float2 p) {
            float v = 0.0;
            float amp = 0.5;
            for (int i = 0; i < 3; i++) {
                v += amp * noise(p);
                p = p * 2.02 + float2(13.7, 7.3);
                amp *= 0.5;
            }
            return v;
        }

        half4 main(float2 fragCoord) {
            float2 res = max(uResolution, float2(1.0, 1.0));
            float2 uv = fragCoord / res;
            float aspect = res.x / res.y;
            float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.5);

            // Base 3-stop atmospheric sky gradient
            float3 sky = mix(uColorTop.rgb, uColorMid.rgb, smoothstep(0.0, 0.55, uv.y));
            sky = mix(sky, uColorHorizon.rgb, smoothstep(0.48, 1.0, uv.y));

            //Celestial moon & soft anime atmospheric halo in upper right
            float2 moonPos = float2(0.24 * aspect, -0.22);
            float moonDist = length(p - moonPos);
            float halo = exp(-moonDist * 3.8) * 0.42;
            float coreMoon = smoothstep(0.095, 0.088, moonDist);
            float crescentCut = smoothstep(0.085, 0.075, length(p - (moonPos + float2(0.032, -0.022))));
            float crescent = clamp(coreMoon - crescentCut * 0.92, 0.0, 1.0);

            sky += uAccentColor.rgb * halo;
            sky = mix(sky, float3(0.96, 0.98, 1.0), crescent * 0.92);

            // Drifting translucent anime cloud ribbons
            float2 cloudUv = float2(uv.x * 2.4 + uTime * 0.018, uv.y * 4.5);
            float clouds = fbm(cloudUv);
            float cloudBand = smoothstep(0.45, 0.85, clouds) * smoothstep(0.15, 0.55, uv.y) * (1.0 - smoothstep(0.65, 0.98, uv.y));
            sky += mix(uColorHorizon.rgb, uAccentColor.rgb, 0.35) * cloudBand * 0.28;

            // Subtle twinkling starfield in upper sky
            float2 starGrid = floor(uv * float2(42.0 * aspect, 42.0));
            float starSeed = hash21(starGrid);
            if (starSeed > 0.965 && uv.y < 0.62) {
                float2 starLocal = fract(uv * float2(42.0 * aspect, 42.0)) - 0.5;
                float d = length(starLocal);
                float twinkle = 0.55 + 0.45 * sin(uTime * 2.1 + starSeed * 60.0);
                float starGlow = smoothstep(0.24, 0.02, d) * twinkle * (1.0 - uv.y);
                sky += float3(0.92, 0.96, 1.0) * starGlow * 0.85;
            }

            // Horizon atmospheric mist glow
            float horizonMist = exp(-abs(uv.y - 0.72) * 7.5) * 0.22;
            sky += uAccentColor.rgb * horizonMist;

            return half4(clamp(sky, 0.0, 1.0), 1.0);
        }
    """

    /**
     * AGSL fragment shader for Liquid Glass surface caustics, edge refraction, and specular sheen.
     */
    const val LIQUID_GLASS_SURFACE_AGSL = """
        uniform float2 uResolution;
        uniform float uTime;
        uniform float uRefraction;
        uniform float4 uTintColor;
        uniform float4 uAccentColor;

        half4 main(float2 fragCoord) {
            float2 res = max(uResolution, float2(1.0, 1.0));
            float2 uv = fragCoord / res;

            // Organic liquid caustic wave
            float waveA = sin(uv.x * 5.2 + uTime * 0.45 + cos(uv.y * 3.8 - uTime * 0.3));
            float waveB = cos(uv.y * 6.0 - uTime * 0.35 + sin(uv.x * 4.1));
            float caustic = (waveA * 0.5 + waveB * 0.5) * 0.5 + 0.5;

            // Diagonal top-left specular glass reflection
            float diag = (1.0 - uv.x * 0.65 - uv.y * 0.85);
            float specular = smoothstep(0.25, 0.95, diag) * 0.16 * uRefraction;

            // Fresnel rim luminance near card perimeter
            float2 edge = min(uv, 1.0 - uv);
            float rimDist = min(edge.x, edge.y);
            float rim = smoothstep(0.14, 0.0, rimDist) * 0.14 * uRefraction;

            float3 base = uTintColor.rgb;
            base += uAccentColor.rgb * (caustic * 0.09 * uRefraction + rim * 0.55);
            base += float3(1.0, 1.0, 1.0) * (specular + rim * 0.45);

            float alpha = clamp(uTintColor.a + specular * 0.45 + rim * 0.35, 0.10, 0.62);
            return half4(clamp(base, 0.0, 1.0), alpha);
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

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createBackdropShader(): RuntimeShader = RuntimeShader(ANIME_BACKDROP_AGSL)

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createGlassSurfaceShader(): RuntimeShader = RuntimeShader(LIQUID_GLASS_SURFACE_AGSL)
}

/**
 * Reusable Liquid Glass container combining translucent frosted layers, AGSL specular refraction
 * (API 33+) or gradient sheen fallback (API 26-32), and crisp inner rim highlights.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    accentColor: Color = Color(0xFF7CE8FF),
    tintColor: Color = Color(0x3611192E),
    refractionIntensity: Float = 0.78f,
    shaderTime: Float = 0f,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val rimBrush = remember(accentColor, refractionIntensity) {
        Brush.linearGradient(
            colors = listOf(
                GlassRimBright.copy(alpha = (0.45f * refractionIntensity).coerceIn(0.12f, 0.65f)),
                GlassRimCyan.copy(alpha = (0.32f * refractionIntensity).coerceIn(0.08f, 0.45f)),
                accentColor.copy(alpha = (0.20f * refractionIntensity).coerceIn(0.05f, 0.35f)),
                GlassRimShadow
            )
        )
    }

    val useAgsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val surfaceShader = remember(useAgsl) {
        if (useAgsl && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            LiquidGlassRenderer.createGlassSurfaceShader()
        } else {
            null
        }
    }

    val glassBackgroundModifier = Modifier.drawBehind {
        if (surfaceShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            surfaceShader.setFloatUniform("uResolution", size.width, size.height)
            surfaceShader.setFloatUniform("uTime", shaderTime)
            surfaceShader.setFloatUniform("uRefraction", refractionIntensity)
            surfaceShader.setFloatUniform(
                "uTintColor",
                tintColor.red,
                tintColor.green,
                tintColor.blue,
                tintColor.alpha
            )
            surfaceShader.setFloatUniform(
                "uAccentColor",
                accentColor.red,
                accentColor.green,
                accentColor.blue,
                accentColor.alpha
            )
            drawRect(brush = ShaderBrush(surfaceShader))
        } else {
            // High-craft API 26-32 fallback with specular sheen & liquid reflection
            drawRect(color = tintColor)
            val phase = shaderTime * 0.4f
            val shimmerX = size.width * (0.28f + 0.12f * sin(phase))
            val shimmerY = size.height * (0.18f + 0.08f * cos(phase))
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f * refractionIntensity),
                        accentColor.copy(alpha = 0.07f * refractionIntensity),
                        Color.Transparent
                    ),
                    center = Offset(shimmerX, shimmerY),
                    radius = maxOf(size.width, size.height) * 0.95f
                )
            )
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.10f * refractionIntensity),
                        Color.Transparent,
                        accentColor.copy(alpha = 0.05f * refractionIntensity)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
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
 * Lightweight frosted pill modifier for small badges, scrubber tracks, and chips.
 */
fun Modifier.frostedPillSurface(
    shape: Shape = RoundedCornerShape(50),
    fillColor: Color = Color(0x38121B30),
    rimColor: Color = Color(0x45FFFFFF)
): Modifier = this
    .clip(shape)
    .background(fillColor)
    .border(width = 0.8.dp, color = rimColor, shape = shape)

internal fun degreesToRadians(deg: Float): Float = (deg * PI.toFloat()) / 180f
