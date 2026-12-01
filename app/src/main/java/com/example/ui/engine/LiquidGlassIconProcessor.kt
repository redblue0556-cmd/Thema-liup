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
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Programmatic 3D Dark Liquid Glass Icon Processor.
 *
 * Transforms any standard Android app [Drawable] or [Bitmap] into a rounded-square
 * dark metallic 3D glass icon with inner shadows, clean white minimalist glyph rendering,
 * and a glossy diagonal specular reflection overlay—eliminating heavy raster assets.
 */
object LiquidGlassIconProcessor {

    data class GlassMaskOptions(
        val outputSizePx: Int = 192,
        val glyphScale: Float = 0.58f,
        val cornerRadiusRatio: Float = 0.24f,
        val glossIntensity: Float = 0.85f,
        val metallicDepth: Float = 1.0f,
        val pureWhiteGlyph: Boolean = true
    )

    fun processDrawable(
        drawable: Drawable,
        options: GlassMaskOptions = GlassMaskOptions()
    ): ImageBitmap {
        val rawSize = (options.outputSizePx * options.glyphScale).toInt().coerceAtLeast(32)
        val sourceBitmap = drawableToBitmap(drawable, rawSize)
        return processBitmap(sourceBitmap, options).asImageBitmap()
    }

    fun processImageBitmap(
        imageBitmap: ImageBitmap,
        options: GlassMaskOptions = GlassMaskOptions()
    ): ImageBitmap {
        return processBitmap(imageBitmap.asAndroidBitmap(), options).asImageBitmap()
    }

    fun processBitmap(
        source: Bitmap,
        options: GlassMaskOptions = GlassMaskOptions()
    ): Bitmap {
        val size = options.outputSizePx
        val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        val inset = size * 0.06f
        val rect = RectF(inset, inset, size - inset, size - inset)
        val radius = rect.width() * options.cornerRadiusRatio.coerceIn(0.10f, 0.45f)

        // 1. Ambient drop shadow underneath the 3D glass tile
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(110, 0, 0, 0)
        }
        val shadowRect = RectF(rect.left, rect.top + size * 0.02f, rect.right, rect.bottom + size * 0.025f)
        canvas.drawRoundRect(shadowRect, radius, radius, shadowPaint)

        // 2. Dark metallic 3D glass backplate with smooth diagonal gradient
        val topHighlight = lerpGray(0x2B, 0x36, 1f - options.metallicDepth * 0.35f)
        val midSlate = lerpGray(0x18, 0x20, 1f - options.metallicDepth * 0.4f)
        val bottomObsidian = lerpGray(0x0B, 0x10, 1f - options.metallicDepth * 0.4f)

        val backplatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                intArrayOf(
                    Color.rgb(topHighlight, topHighlight + 4, topHighlight + 12),
                    Color.rgb(midSlate, midSlate + 3, midSlate + 9),
                    Color.rgb(bottomObsidian, bottomObsidian + 2, bottomObsidian + 7)
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, backplatePaint)

        // 3. Soft inner bevel shadow along bottom-right edge
        val innerRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = size * 0.022f
            shader = LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                intArrayOf(
                    Color.argb((72 * options.glossIntensity).toInt(), 255, 255, 255),
                    Color.argb(14, 255, 255, 255),
                    Color.argb(0, 0, 0, 0),
                    Color.argb(120, 0, 0, 0)
                ),
                floatArrayOf(0f, 0.35f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val innerRect = RectF(
            rect.left + size * 0.012f,
            rect.top + size * 0.012f,
            rect.right - size * 0.012f,
            rect.bottom - size * 0.012f
        )
        canvas.drawRoundRect(innerRect, radius * 0.94f, radius * 0.94f, innerRimPaint)

        // 4. Monochrome white minimalist glyph scaled & centered inside squircle
        val glyphSize = (rect.width() * options.glyphScale).toInt().coerceAtLeast(16)
        val scaledGlyph = if (source.width == glyphSize && source.height == glyphSize) {
            source
        } else {
            Bitmap.createScaledBitmap(source, glyphSize, glyphSize, true)
        }

        val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = buildGlyphColorFilter(options.pureWhiteGlyph)
        }

        val glyphLeft = (size - glyphSize) / 2f
        val glyphTop = (size - glyphSize) / 2f

        val saveLayerId = canvas.saveLayer(rect, null)
        canvas.drawBitmap(scaledGlyph, glyphLeft, glyphTop, glyphPaint)

        // Clip glyph strictly inside the squircle bounds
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

        // 5. Glossy diagonal top-left liquid glass reflection sweep
        val glossAlpha = (64 * options.glossIntensity).toInt().coerceIn(0, 120)
        val glossPath = Path().apply {
            addRoundRect(rect, radius, radius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(glossPath)
        val sheenPath = Path().apply {
            moveTo(rect.left, rect.top)
            lineTo(rect.right, rect.top)
            lineTo(rect.right, rect.top + rect.height() * 0.14f)
            quadTo(
                rect.centerX(),
                rect.top + rect.height() * 0.42f,
                rect.left,
                rect.top + rect.height() * 0.54f
            )
            close()
        }
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left,
                rect.top,
                rect.centerX(),
                rect.top + rect.height() * 0.55f,
                intArrayOf(
                    Color.argb(glossAlpha, 255, 255, 255),
                    Color.argb((glossAlpha * 0.35f).toInt(), 210, 232, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(sheenPath, sheenPaint)
        canvas.restore()

        // 6. Crisp outer specular glass refraction border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (size * 0.014f).coerceAtLeast(1.5f)
            shader = LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                intArrayOf(
                    Color.argb((130 * options.glossIntensity).toInt(), 255, 255, 255),
                    Color.argb((45 * options.glossIntensity).toInt(), 180, 226, 255),
                    Color.argb(14, 255, 255, 255),
                    Color.argb((55 * options.glossIntensity).toInt(), 255, 255, 255)
                ),
                floatArrayOf(0f, 0.35f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)

        return result
    }

    private fun buildGlyphColorFilter(pureWhite: Boolean): ColorMatrixColorFilter {
        val desaturate = ColorMatrix().apply { setSaturation(0f) }
        val lift = if (pureWhite) {
            ColorMatrix(
                floatArrayOf(
                    0.55f, 0f, 0f, 0f, 145f,
                    0f, 0.55f, 0f, 0f, 148f,
                    0f, 0f, 0.55f, 0f, 155f,
                    0f, 0f, 0f, 0.96f, 0f
                )
            )
        } else {
            ColorMatrix(
                floatArrayOf(
                    1.15f, 0f, 0f, 0f, 36f,
                    0f, 1.15f, 0f, 0f, 38f,
                    0f, 0f, 1.15f, 0f, 44f,
                    0f, 0f, 0f, 0.94f, 0f
                )
            )
        }
        desaturate.postConcat(lift)
        return ColorMatrixColorFilter(desaturate)
    }

    private fun drawableToBitmap(drawable: Drawable, targetSizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            return if (bmp.width == targetSizePx && bmp.height == targetSizePx) {
                bmp
            } else {
                Bitmap.createScaledBitmap(bmp, targetSizePx, targetSizePx, true)
            }
        }
        val bitmap = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, targetSizePx, targetSizePx)
        drawable.draw(canvas)
        return bitmap
    }

    private fun lerpGray(low: Int, high: Int, t: Float): Int =
        (low + (high - low) * t.coerceIn(0f, 1f)).toInt()
}
