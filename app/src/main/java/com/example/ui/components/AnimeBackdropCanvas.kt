package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AnimeBackdropScene
import com.example.ui.engine.LiquidGlassRenderer
import kotlin.math.PI
import kotlin.math.sin

private data class SakuraMote(
    val seedX: Float,
    val seedY: Float,
    val speed: Float,
    val sizeScale: Float,
    val phase: Float
)

/**
 * Renders the user's featured Anime Sky illustration wallpaper ([AnimeBackdropScene.ANIME_WALLPAPER])
 * with zero idle GPU drain, or procedural AGSL / Canvas anime scenes as optional presets.
 */
@Composable
fun AnimeBackdropCanvas(
    scene: AnimeBackdropScene,
    shaderTime: Float,
    blurStrengthDp: Float,
    isDrawerOpen: Boolean,
    modifier: Modifier = Modifier
) {
    val dynamicBlurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isDrawerOpen && blurStrengthDp > 0.5f) {
        Modifier.blur((blurStrengthDp * 0.70f).coerceIn(0f, 18f).dp)
    } else {
        Modifier
    }

    if (scene == AnimeBackdropScene.ANIME_WALLPAPER) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .then(dynamicBlurModifier)
        ) {
            Image(
                painter = painterResource(R.drawable.anime_girl_wallpaper),
                contentDescription = "Anime Sky Wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle top & bottom gradient scrim solely to keep system bar & dock contrast clean
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0x280B1424),
                            Color.Transparent,
                            Color.Transparent,
                            Color(0x38080E1A)
                        )
                    )
                )
            }
        }
        return
    }

    val backdropShader = remember { LiquidGlassRenderer.tryCreateBackdropShader() }

    val motes = remember {
        List(16) { idx ->
            SakuraMote(
                seedX = ((idx * 73 + 19) % 100) / 100f,
                seedY = ((idx * 41 + 7) % 100) / 100f,
                speed = 0.045f + (idx % 5) * 0.014f,
                sizeScale = 0.7f + (idx % 4) * 0.25f,
                phase = idx * 0.85f
            )
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .then(dynamicBlurModifier)
    ) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        var drewAgsl = false
        if (backdropShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            drewAgsl = runCatching {
                backdropShader.setFloatUniform("uResolution", w, h)
                backdropShader.setFloatUniform("uTime", shaderTime)
                backdropShader.setFloatUniform(
                    "uColorTop",
                    scene.primaryHex.red,
                    scene.primaryHex.green,
                    scene.primaryHex.blue,
                    1f
                )
                backdropShader.setFloatUniform(
                    "uColorMid",
                    scene.secondaryHex.red,
                    scene.secondaryHex.green,
                    scene.secondaryHex.blue,
                    1f
                )
                backdropShader.setFloatUniform(
                    "uColorHorizon",
                    scene.horizonHex.red,
                    scene.horizonHex.green,
                    scene.horizonHex.blue,
                    1f
                )
                backdropShader.setFloatUniform(
                    "uAccentColor",
                    scene.accentHex.red,
                    scene.accentHex.green,
                    scene.accentHex.blue,
                    1f
                )
                drawRect(brush = ShaderBrush(backdropShader))
                true
            }.getOrDefault(false)
        }

        if (!drewAgsl) {
            drawFallbackAnimeSky(scene = scene, time = shaderTime)
        }

        drawAnimeHorizonSilhouette(scene = scene)
        drawDriftingMotes(scene = scene, motes = motes, time = shaderTime)
    }
}

private fun DrawScope.drawFallbackAnimeSky(scene: AnimeBackdropScene, time: Float) {
    val w = size.width
    val h = size.height

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(scene.primaryHex, scene.secondaryHex, scene.horizonHex)
        )
    )

    val moonCenter = Offset(w * 0.74f, h * 0.25f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                scene.accentHex.copy(alpha = 0.36f),
                scene.accentHex.copy(alpha = 0.10f),
                Color.Transparent
            ),
            center = moonCenter,
            radius = w * 0.48f
        ),
        center = moonCenter,
        radius = w * 0.48f
    )

    val moonRadius = w * 0.085f
    drawCircle(
        color = Color(0xFFF3F7FF).copy(alpha = 0.90f),
        radius = moonRadius,
        center = moonCenter
    )
    drawCircle(
        color = scene.secondaryHex.copy(alpha = 0.95f),
        radius = moonRadius * 0.88f,
        center = moonCenter + Offset(moonRadius * 0.34f, -moonRadius * 0.22f)
    )

    val drift = sin(time * 0.2f) * w * 0.06f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                scene.accentHex.copy(alpha = 0.16f),
                Color.Transparent
            ),
            center = Offset(w * 0.32f + drift, h * 0.56f),
            radius = w * 0.65f
        ),
        center = Offset(w * 0.32f + drift, h * 0.56f),
        radius = w * 0.65f
    )
}

private fun DrawScope.drawAnimeHorizonSilhouette(scene: AnimeBackdropScene) {
    val w = size.width
    val h = size.height

    val farRidge = Path().apply {
        moveTo(0f, h * 0.77f)
        lineTo(w * 0.18f, h * 0.71f)
        lineTo(w * 0.38f, h * 0.745f)
        lineTo(w * 0.62f, h * 0.685f)
        lineTo(w * 0.84f, h * 0.73f)
        lineTo(w, h * 0.695f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(path = farRidge, color = scene.secondaryHex.copy(alpha = 0.68f))

    val nearRidge = Path().apply {
        moveTo(0f, h * 0.83f)
        lineTo(w * 0.26f, h * 0.785f)
        lineTo(w * 0.52f, h * 0.82f)
        lineTo(w * 0.79f, h * 0.77f)
        lineTo(w, h * 0.81f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        path = nearRidge,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF060811).copy(alpha = 0.90f), Color(0xFF04050B)),
            startY = h * 0.76f,
            endY = h
        )
    )
}

private fun DrawScope.drawDriftingMotes(
    scene: AnimeBackdropScene,
    motes: List<SakuraMote>,
    time: Float
) {
    val w = size.width
    val h = size.height
    val isSakura = scene == AnimeBackdropScene.TWILIGHT_SHRINE || scene == AnimeBackdropScene.MOONLIT_SAKURA

    motes.forEach { mote ->
        val progressY = (mote.seedY + time * mote.speed) % 1f
        val sway = sin((time * 1.3f + mote.phase).toDouble()).toFloat() * w * 0.035f
        val cx = ((mote.seedX * w + sway + time * w * 0.012f) % w + w) % w
        val cy = progressY * h * 0.88f

        val alphaFade = sin(progressY * PI.toFloat()).coerceIn(0f, 1f) * 0.72f
        if (isSakura) {
            val petalLen = 5.5.dp.toPx() * mote.sizeScale
            val petalWid = 3.2.dp.toPx() * mote.sizeScale
            val angleDeg = (time * 32f + mote.phase * 57f) % 360f
            rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
                val petal = Path().apply {
                    moveTo(cx, cy - petalLen * 0.5f)
                    quadraticTo(cx + petalWid, cy, cx, cy + petalLen * 0.5f)
                    quadraticTo(cx - petalWid, cy, cx, cy - petalLen * 0.5f)
                    close()
                }
                drawPath(path = petal, color = scene.accentHex.copy(alpha = alphaFade))
            }
        } else {
            val r = 2.4.dp.toPx() * mote.sizeScale
            drawCircle(
                color = scene.accentHex.copy(alpha = alphaFade * 0.85f),
                radius = r,
                center = Offset(cx, cy)
            )
        }
    }
}
