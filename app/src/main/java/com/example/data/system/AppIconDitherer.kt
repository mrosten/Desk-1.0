package com.example.data.system

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.max
import kotlin.math.min

/**
 * Converts Android app icon drawables into crisp color bitmaps and authentic
 * 1-bit Bayer 4x4 ordered-dithered monochrome bitmaps reminiscent of 1985 GUIs.
 */
object AppIconDitherer {

    private val bayer4x4 = arrayOf(
        intArrayOf(0, 8, 2, 10),
        intArrayOf(12, 4, 14, 6),
        intArrayOf(3, 11, 1, 9),
        intArrayOf(15, 7, 13, 5),
    )

    fun renderColorBitmap(drawable: Drawable, sizePx: Int = 96): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bitmap
    }

    fun toColorImageBitmap(drawable: Drawable, sizePx: Int = 96): ImageBitmap {
        return renderColorBitmap(drawable, sizePx).asImageBitmap()
    }

    fun toMonoDitherImageBitmap(source: Bitmap, targetSizePx: Int = 44): ImageBitmap {
        val scaled = if (source.width != targetSizePx || source.height != targetSizePx) {
            Bitmap.createScaledBitmap(source, targetSizePx, targetSizePx, true)
        } else {
            source
        }

        val width = scaled.width
        val height = scaled.height
        val pixels = IntArray(width * height)
        scaled.getPixels(pixels, 0, width, 0, 0, width, height)

        val luma = FloatArray(pixels.size)
        val opaqueLumas = ArrayList<Float>(pixels.size)

        for (i in pixels.indices) {
            val c = pixels[i]
            val a = Color.alpha(c) / 255f
            val r = Color.red(c) / 255f
            val g = Color.green(c) / 255f
            val b = Color.blue(c) / 255f
            // Composite over crisp paper white so transparent silhouettes stay legible.
            val br = r * a + (1f - a)
            val bg = g * a + (1f - a)
            val bb = b * a + (1f - a)
            val lum = 0.299f * br + 0.587f * bg + 0.114f * bb
            luma[i] = lum
            if (a > 0.25f) {
                opaqueLumas.add(lum)
            }
        }

        var low = 0.08f
        var high = 0.92f
        if (opaqueLumas.size > 16) {
            opaqueLumas.sort()
            low = opaqueLumas[(opaqueLumas.size * 0.08f).toInt()].coerceIn(0f, 0.45f)
            high = opaqueLumas[(opaqueLumas.size * 0.92f).toInt()].coerceIn(0.55f, 1f)
        }
        val span = max(0.18f, high - low)

        val outPixels = IntArray(pixels.size)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val idx = y * width + x
                val c = pixels[idx]
                val a = Color.alpha(c)
                if (a < 32) {
                    outPixels[idx] = Color.TRANSPARENT
                    continue
                }
                val norm = ((luma[idx] - low) / span).coerceIn(0f, 1f)
                val threshold = (bayer4x4[y and 3][x and 3] + 0.5f) / 16f
                // Slight ink bias keeps thin retro shapes sharp instead of washed out.
                val adjusted = min(1f, max(0f, norm * 0.96f))
                outPixels[idx] = if (adjusted < threshold) Color.BLACK else Color.WHITE
            }
        }

        // Light edge outline if nearly all pixels turned white (e.g. solid white square icons).
        var blackCount = 0
        var opaqueCount = 0
        for (px in outPixels) {
            if (px != Color.TRANSPARENT) {
                opaqueCount++
                if (px == Color.BLACK) blackCount++
            }
        }
        if (opaqueCount > 0 && blackCount < opaqueCount / 16) {
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val idx = y * width + x
                    val isEdge = x == 0 || y == 0 || x == width - 1 || y == height - 1
                    if (isEdge && outPixels[idx] != Color.TRANSPARENT) {
                        outPixels[idx] = Color.BLACK
                    }
                }
            }
        }

        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        out.setPixels(outPixels, 0, width, 0, 0, width, height)
        if (scaled !== source) {
            scaled.recycle()
        }
        return out.asImageBitmap()
    }
}
