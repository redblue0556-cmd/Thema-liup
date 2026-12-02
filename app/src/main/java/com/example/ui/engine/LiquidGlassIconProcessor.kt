package com.example.ui.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Programmatic Clear Liquid Glass / Water-Bubble Icon Processor.
 *
 * Converts standard app icons into transparent water-bubble glass squircles with
 * crystal specular meniscus highlights, internal light-bounce caustics, and crisp
 * white minimalist glyphs. Safely clones HARDWARE bitmaps to ARGB_8888 to prevent
 * software-canvas crashes across OEM devices.
 */
object LiquidGlassIconProcessor {

    data class GlassMaskOptions(
        val outputSizePx: Int = 192,
        val glyphScale: Float = 0.56f,
        val cornerRadiusRatio: Float = 0.28f,
        val glossIntensity: Float = 0.90f,
        val metallicDepth: Float = 0.35f,
        val pureWhiteGlyph: Boolean = true
    )

    fun processDrawable(
        drawable: Drawable,
        options: GlassMaskOptions = GlassMaskOptions()
    ): ImageBitmap? {
        return runCatching {
            val rawSize = (options.outputSizePx * options.glyphScale).toInt().coerceAtLeast(32)
            val sourceBitmap = drawableToSoftwareBitmap(drawable, rawSize)
            processBitmap(sourceBitmap, options).asImageBitmap()
        }.getOrNull()
    }

    fun processImageBitmap(
        imageBitmap: ImageBitmap,
        options: GlassMaskOptions = GlassMaskOptions()
    ): ImageBitmap? {
        return runCatching {
            processBitmap(imageBitmap.asAndroidBitmap(), options).asImageBitmap()
        }.getOrNull()
    }

    fun processBitmap(
        source: Bitmap,
        options: GlassMaskOptions = GlassMaskOptions()
    ): Bitmap {
        val safeSource = ensureSoftwareArgb8888(source)
        val size = options.outputSizePx
        val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        val inset = size * 0.06f
        val rect = RectF(inset, inset, size - inset, size - inset)
        val radius = rect.width() * options.cornerRadiusRatio.coerceIn(0.12f, 0.48f)

        // 1. Subtle soft ambient droplet shadow underneath
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 10, 18, 32)
        }
        val shadowRect = RectF(rect.left, rect.top + size * 0.02f, rect.right, rect.bottom + size * 0.028f)
        canvas.drawRoundRect(shadowRect, radius, radius, shadowPaint)

        // 2. Crystal-clear water-bubble body (high transparency, refractive ice-tint)
        val baseDarkness = (options.metallicDepth * 78).toInt().coerceIn(10, 90)
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                intArrayOf(
                    Color.argb((66 * options.glossIntensity).toInt().coerceIn(24, 90), 255, 255, 255),
                    Color.argb(baseDarkness, 24, 42, 68),
                    Color.argb((42 * options.glossIntensity).toInt().coerceIn(18, 70), 196, 236, 255)
                ),
                floatArrayOf(0f, 0.50f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, bodyPaint)

        // 3. Soft internal caustic bounce along lower curved rim (like a real water droplet)
        val causticPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                rect.centerX(),
                rect.bottom - rect.height() * 0.14f,
                rect.width() * 0.65f,
                intArrayOf(
                    Color.argb((74 * options.glossIntensity).toInt().coerceIn(18, 95), 220, 245, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.save()
        val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        canvas.clipPath(clipPath)
        canvas.drawRoundRect(rect, radius, radius, causticPaint)
        canvas.restore()

        // 4. Clean white minimalist glyph scaled & clipped inside the glass bubble
        val glyphSize = (rect.width() * options.glyphScale).toInt().coerceAtLeast(16)
        val scaledGlyph = if (safeSource.width == glyphSize && safeSource.height == glyphSize) {
            safeSource
        } else {
            Bitmap.createScaledBitmap(safeSource, glyphSize, glyphSize, true)
        }

        val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = buildGlyphColorFilter(options.pureWhiteGlyph)
        }

        val glyphLeft = (size - glyphSize) / 2f
        val glyphTop = (size - glyphSize) / 2f
        val innerRect = RectF(
            rect.left + size * 0.015f,
            rect.top + size * 0.015f,
            rect.right - size * 0.015f,
            rect.bottom - size * 0.015f
        )

        val saveLayerId = canvas.saveLayer(rect, null)
        canvas.drawBitmap(scaledGlyph, glyphLeft, glyphTop, glyphPaint)

        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
        val maskBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val maskCanvas = Canvas(maskBitmap)
        maskCanvas.drawRoundRect(innerRect, radius * 0.92f, radius * 0.92f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        })
        canvas.drawBitmap(maskBitmap, 0f, 0f, maskPaint)
        canvas.restoreToCount(saveLayerId)
        maskBitmap.recycle()

        // 5. Convex bubble specular crescent at top-left (realistic water-drop light reflection)
        canvas.save()
        canvas.clipPath(clipPath)
        val bubbleOval = RectF(
            rect.left + rect.width() * 0.08f,
            rect.top + rect.height() * 0.04f,
            rect.right - rect.width() * 0.14f,
            rect.top + rect.height() * 0.44f
        )
        val specularPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                bubbleOval.left,
                bubbleOval.top,
                bubbleOval.left,
                bubbleOval.bottom,
                intArrayOf(
                    Color.argb((125 * options.glossIntensity).toInt().coerceIn(25, 160), 255, 255, 255),
                    Color.argb((28 * options.glossIntensity).toInt().coerceIn(6, 55), 230, 248, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawOval(bubbleOval, specularPaint)
        canvas.restore()

        // 6. Crisp prismatic crystal glass meniscus rim
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (size * 0.016f).coerceAtLeast(1.8f)
            shader = LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                intArrayOf(
                    Color.argb((210 * options.glossIntensity).toInt().coerceIn(50, 235), 255, 255, 255),
                    Color.argb((95 * options.glossIntensity).toInt().coerceIn(25, 130), 185, 238, 255),
                    Color.argb(40, 255, 220, 245),
                    Color.argb((130 * options.glossIntensity).toInt().coerceIn(30, 165), 255, 255, 255)
                ),
                floatArrayOf(0f, 0.35f, 0.70f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)

        return result
    }

    private fun ensureSoftwareArgb8888(bitmap: Bitmap): Bitmap {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
            return bitmap.copy(Bitmap.Config.ARGB_8888, false)
                ?: Bitmap.createBitmap(bitmap.width.coerceAtLeast(1), bitmap.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        }
        if (bitmap.config != Bitmap.Config.ARGB_8888) {
            return bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
        }
        return bitmap
    }

    private fun buildGlyphColorFilter(pureWhite: Boolean): ColorMatrixColorFilter {
        val desaturate = ColorMatrix().apply { setSaturation(0f) }
        val lift = if (pureWhite) {
            ColorMatrix(
                floatArrayOf(
                    0.45f, 0f, 0f, 0f, 175f,
                    0f, 0.45f, 0f, 0f, 178f,
                    0f, 0f, 0.45f, 0f, 185f,
                    0f, 0f, 0f, 0.98f, 0f
                )
            )
        } else {
            ColorMatrix(
                floatArrayOf(
                    1.12f, 0f, 0f, 0f, 38f,
                    0f, 1.12f, 0f, 0f, 40f,
                    0f, 0f, 1.12f, 0f, 46f,
                    0f, 0f, 0f, 0.95f, 0f
                )
            )
        }
        desaturate.postConcat(lift)
        return ColorMatrixColorFilter(desaturate)
    }

    private fun drawableToSoftwareBitmap(drawable: Drawable, targetSizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val safe = ensureSoftwareArgb8888(drawable.bitmap)
            return if (safe.width == targetSizePx && safe.height == targetSizePx) {
                safe
            } else {
                Bitmap.createScaledBitmap(safe, targetSizePx, targetSizePx, true)
            }
        }
        val bitmap = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, targetSizePx, targetSizePx)
        drawable.draw(canvas)
        return bitmap
    }
}
