package com.nox.keyboard.themes

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

/**
 * Memory-safe downsampling loader for custom keyboard background images.
 * Prevents oversized camera photos from exhausting IME process memory.
 */
object SafeBackgroundImageLoader {

    const val MAX_WIDTH_PX: Int = 1080
    const val MAX_HEIGHT_PX: Int = 720

    fun calculateInSampleSize(
        rawWidth: Int,
        rawHeight: Int,
        reqWidth: Int = MAX_WIDTH_PX,
        reqHeight: Int = MAX_HEIGHT_PX,
    ): Int {
        if (rawWidth <= 0 || rawHeight <= 0 || reqWidth <= 0 || reqHeight <= 0) return 1
        var inSampleSize = 1
        if (rawHeight > reqHeight || rawWidth > reqWidth) {
            val halfHeight = rawHeight / 2
            val halfWidth = rawWidth / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    fun decodeDownsampled(
        filePath: String,
        reqWidth: Int = MAX_WIDTH_PX,
        reqHeight: Int = MAX_HEIGHT_PX,
    ): Bitmap? {
        val file = File(filePath)
        if (!file.exists() || !file.canRead()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return runCatching {
            BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
        }.getOrNull()
    }
}
