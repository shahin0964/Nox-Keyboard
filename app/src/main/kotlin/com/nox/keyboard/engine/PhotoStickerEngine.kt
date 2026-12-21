package com.nox.keyboard.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import java.io.File

enum class StickerShape(val label: String) { CIRCLE("Circle"), ROUNDED("Rounded"), HEART("Heart") }

/**
 * Turns any photo into a WhatsApp-style sticker (v1.1.0):
 * cropped into a shape, thick white die-cut border, soft shadow and an optional bold Bangla caption.
 */
object PhotoStickerEngine {

    const val SIZE = 512

    /** Decodes a picked photo at a safe size (never loads a 50 MP photo fully into memory). */
    fun decodeSampled(context: Context, uri: Uri, maxSide: Int = 1024): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxSide || bounds.outHeight / (sample * 2) >= maxSide) sample *= 2
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }
    }.getOrNull()

    private fun shapePath(shape: StickerShape, r: RectF): Path = Path().apply {
        when (shape) {
            StickerShape.CIRCLE -> addOval(r, Path.Direction.CW)
            StickerShape.ROUNDED -> addRoundRect(r, r.width() * 0.16f, r.height() * 0.16f, Path.Direction.CW)
            StickerShape.HEART -> {
                val w = r.width()
                val h = r.height()
                val x = r.left
                val y = r.top
                moveTo(x + w / 2f, y + h * 0.95f)
                cubicTo(x - w * 0.12f, y + h * 0.55f, x + w * 0.05f, y + h * 0.02f, x + w / 2f, y + h * 0.26f)
                cubicTo(x + w * 0.95f, y + h * 0.02f, x + w * 1.12f, y + h * 0.55f, x + w / 2f, y + h * 0.95f)
                close()
            }
        }
    }

    fun render(photo: Bitmap, shape: StickerShape, caption: String, captionColor: Int, sizePx: Int = SIZE): Bitmap {
        val size = sizePx.toFloat()
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val hasCaption = caption.isNotBlank()
        val border = size * 0.035f
        val area = if (hasCaption) RectF(size * 0.10f, size * 0.04f, size * 0.90f, size * 0.80f)
        else RectF(size * 0.07f, size * 0.07f, size * 0.93f, size * 0.93f)
        val path = shapePath(shape, area)

        // Shadow + white die-cut border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = border * 2f
            strokeJoin = Paint.Join.ROUND
            color = Color.WHITE
            setShadowLayer(size * 0.018f, 0f, size * 0.01f, 0x55000000)
        }
        canvas.drawPath(path, borderPaint)

        // Photo, center-cropped into the shape
        val scale = maxOf(area.width() / photo.width, area.height() / photo.height)
        val dx = area.left + (area.width() - photo.width * scale) / 2f
        val dy = area.top + (area.height() - photo.height * scale) / 2f
        val shader = BitmapShader(photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply {
                setScale(scale, scale)
                postTranslate(dx, dy)
            })
        }
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader })

        if (hasCaption) {
            val text = caption.trim().take(40)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = size * 0.13f
            }
            while (textPaint.measureText(text) > size * 0.92f && textPaint.textSize > size * 0.06f) {
                textPaint.textSize *= 0.92f
            }
            val y = size * 0.80f + textPaint.textSize * 0.95f
            canvas.save()
            canvas.rotate(-4f, size / 2f, y)
            canvas.drawText(text, size / 2f, y, Paint(textPaint).apply {
                style = Paint.Style.STROKE
                strokeJoin = Paint.Join.ROUND
                strokeWidth = textPaint.textSize * 0.32f
                color = Color.WHITE
                setShadowLayer(size * 0.012f, 0f, size * 0.008f, 0x66000000)
            })
            canvas.drawText(text, size / 2f, y, Paint(textPaint).apply {
                style = Paint.Style.STROKE
                strokeJoin = Paint.Join.ROUND
                strokeWidth = textPaint.textSize * 0.09f
                color = 0xFF111827.toInt()
            })
            canvas.drawText(text, size / 2f, y, Paint(textPaint).apply { color = captionColor })
            canvas.restore()
        }
        return out
    }
}

/** Your own stickers, saved as PNG files on this phone. */
object MyStickerStore {
    private fun dir(context: Context) = File(context.filesDir, "my_stickers").apply { mkdirs() }

    fun list(context: Context): List<File> =
        dir(context).listFiles()?.filter { it.isFile && it.name.endsWith(".png") }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()

    fun save(context: Context, sticker: Bitmap): File? = runCatching {
        val f = File(dir(context), "my_${System.currentTimeMillis()}.png")
        f.outputStream().use { sticker.compress(Bitmap.CompressFormat.PNG, 100, it) }
        f
    }.getOrNull()

    fun delete(file: File) {
        runCatching { file.delete() }
    }
}
