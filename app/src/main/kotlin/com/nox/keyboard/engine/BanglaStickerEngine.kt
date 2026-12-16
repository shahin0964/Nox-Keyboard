package com.nox.keyboard.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class BanglaStickerItem(
    val id: String,
    val titleBn: String,
    val emoji: String,
    val startColor: Int,
    val endColor: Int,
    val fallbackText: String
)

/**
 * Generates real looping Animated GIF89a Bangla Stickers on-device (100% offline)
 * so they send as animated stickers in WhatsApp, Telegram, Messenger, etc. via commitContent!
 */
object BanglaStickerEngine {

    val stickers: List<BanglaStickerItem> = listOf(
        BanglaStickerItem("salam", "আসসালামু আলাইকুম", "🤲", 0xFF0EA5E9.toInt(), 0xFF6366F1.toInt(), "আসসালামু আলাইকুম 🤲"),
        BanglaStickerItem("kemon", "কেমন আছেন?", "😊", 0xFF8B5CF6.toInt(), 0xFFEC4899.toInt(), "কেমন আছেন? 😊"),
        BanglaStickerItem("valo", "ভালো আছি", "😄", 0xFF10B981.toInt(), 0xFF06B6D4.toInt(), "ভালো আছি 😄"),
        BanglaStickerItem("haha", "হাহাহা!", "😂", 0xFFF59E0B.toInt(), 0xFFEF4444.toInt(), "হাহাহা! 😂"),
        BanglaStickerItem("thanks", "ধন্যবাদ!", "🙏", 0xFF6366F1.toInt(), 0xFF06B6D4.toInt(), "ধন্যবাদ! 🙏"),
        BanglaStickerItem("love", "ভালোবাসি", "❤️", 0xFFEC4899.toInt(), 0xFFE11D48.toInt(), "ভালোবাসি ❤️"),
        BanglaStickerItem("morning", "শুভ সকাল", "☀️", 0xFFF59E0B.toInt(), 0xFFF97316.toInt(), "শুভ সকাল ☀️"),
        BanglaStickerItem("night", "শুভ রাত্রি", "🌙", 0xFF1E3A8A.toInt(), 0xFF6D28D9.toInt(), "শুভ রাত্রি 🌙"),
        BanglaStickerItem("ok", "ওকে বস!", "👍", 0xFF14B8A6.toInt(), 0xFF2563EB.toInt(), "ওকে বস! 👍"),
        BanglaStickerItem("khobor", "কী খবর?", "😎", 0xFF7C3AED.toInt(), 0xFF2563EB.toInt(), "কী খবর? 😎"),
        BanglaStickerItem("aschi", "আসছি!", "🏃", 0xFF22C55E.toInt(), 0xFF0D9488.toInt(), "আসছি! 🏃"),
        BanglaStickerItem("eid", "ঈদ মোবারক", "✨", 0xFFD97706.toInt(), 0xFF7C3AED.toInt(), "ঈদ মোবারক ✨"),
        BanglaStickerItem("bday", "শুভ জন্মদিন", "🎂", 0xFFEC4899.toInt(), 0xFF8B5CF6.toInt(), "শুভ জন্মদিন 🎂"),
        BanglaStickerItem("mashaallah", "মাশাআল্লাহ", "🌟", 0xFF059669.toInt(), 0xFF0284C7.toInt(), "মাশাআল্লাহ 🌟"),
        BanglaStickerItem("inshallah", "ইনশাআল্লাহ", "💚", 0xFF16A34A.toInt(), 0xFF14B8A6.toInt(), "ইনশাআল্লাহ 💚"),
        BanglaStickerItem("bye", "টাটা বাই!", "👋", 0xFF3B82F6.toInt(), 0xFF9333EA.toInt(), "টাটা বাই! 👋")
    )

    fun getOrGenerateAnimatedGif(context: Context, item: BanglaStickerItem): File {
        val dir = File(context.cacheDir, "nox_media").apply { mkdirs() }
        val file = File(dir, "sticker_${item.id}.gif")
        if (file.exists() && file.length() > 500L) return file

        val w = 240
        val h = 120
        val frames = ArrayList<Bitmap>(4)
        val scales = floatArrayOf(0.95f, 1.0f, 1.04f, 1.0f)
        val sparkleShifts = floatArrayOf(-6f, 0f, 6f, 0f)

        for (i in scales.indices) {
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.rgb(15, 23, 42))

            val pad = 10f
            val rect = RectF(pad, pad, w - pad, h - pad)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    if (i % 2 == 0) item.startColor else item.endColor,
                    if (i % 2 == 0) item.endColor else item.startColor,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.save()
            canvas.scale(scales[i], scales[i], w / 2f, h / 2f)
            canvas.drawRoundRect(rect, 32f, 32f, bgPaint)

            // Glossy top highlight
            val gloss = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(65, 255, 255, 255) }
            canvas.drawRoundRect(RectF(pad + 6, pad + 4, w - pad - 6, h * 0.48f), 26f, 26f, gloss)

            // Animated sparkles
            val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(210, 255, 255, 255) }
            canvas.drawCircle(28f + sparkleShifts[i], 28f, 4f, starPaint)
            canvas.drawCircle(w - 28f - sparkleShifts[i], h - 26f, 4.5f, starPaint)

            // Emoji + Bengali title
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textSize = 24f
            }
            canvas.drawText(item.emoji, w / 2f, 46f, textPaint)
            textPaint.textSize = if (item.titleBn.length > 12) 20f else 24f
            canvas.drawText(item.titleBn, w / 2f, 86f, textPaint)
            canvas.restore()

            frames.add(bmp)
        }

        val gifBytes = encodeAnimatedGif(frames, delayCs = 18)
        frames.forEach { it.recycle() }
        FileOutputStream(file).use { it.write(gifBytes) }
        return file
    }

    /**
     * Minimal pure-Kotlin GIF89a animated encoder with 6x6x6 web-safe global color table
     * + standard LZW compression (zero external libraries needed!).
     */
    private fun encodeAnimatedGif(frames: List<Bitmap>, delayCs: Int): ByteArray {
        val w = frames.first().width
        val h = frames.first().height
        val out = ByteArrayOutputStream()

        // Header GIF89a
        out.write("GIF89a".toByteArray())
        writeShort(out, w)
        writeShort(out, h)
        out.write(0xF7) // Global Color Table flag (256 colors)
        out.write(0)
        out.write(0)

        // 256-entry RGB palette (6x6x6 cube = 216 colors + 40 grays)
        for (r in 0 until 6) {
            for (g in 0 until 6) {
                for (b in 0 until 6) {
                    out.write(r * 51)
                    out.write(g * 51)
                    out.write(b * 51)
                }
            }
        }
        for (i in 0 until 40) {
            val v = (i * 255) / 39
            out.write(v); out.write(v); out.write(v)
        }

        // NETSCAPE2.0 looping application extension
        out.write(byteArrayOf(0x21, 0xFF.toByte(), 0x0B))
        out.write("NETSCAPE2.0".toByteArray())
        out.write(byteArrayOf(0x03, 0x01, 0x00, 0x00, 0x00))

        val pixels = IntArray(w * h)
        val indexed = ByteArray(w * h)

        for (bmp in frames) {
            // Graphic Control Extension
            out.write(byteArrayOf(0x21, 0xF9.toByte(), 0x04, 0x04))
            writeShort(out, delayCs)
            out.write(0)
            out.write(0)

            // Image Descriptor
            out.write(0x2C)
            writeShort(out, 0)
            writeShort(out, 0)
            writeShort(out, w)
            writeShort(out, h)
            out.write(0)

            bmp.getPixels(pixels, 0, w, 0, 0, w, h)
            for (i in pixels.indices) {
                val c = pixels[i]
                val r = ((Color.red(c) + 25) / 51).coerceIn(0, 5)
                val g = ((Color.green(c) + 25) / 51).coerceIn(0, 5)
                val b = ((Color.blue(c) + 25) / 51).coerceIn(0, 5)
                indexed[i] = (r * 36 + g * 6 + b).toByte()
            }

            // LZW minimum code size = 8
            out.write(8)
            writeUncompressedLzw(out, indexed)
            out.write(0) // block terminator
        }

        out.write(0x3B) // GIF Trailer
        return out.toByteArray()
    }

    private fun writeShort(out: ByteArrayOutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write((v shr 8) and 0xFF)
    }

    /**
     * Valid LZW stream emitting clear codes every 120 symbols (9-bit codes) —
     * universally decodable by every GIF decoder (WhatsApp, Android, Chrome) and ultra-fast.
     */
    private fun writeUncompressedLzw(out: ByteArrayOutputStream, data: ByteArray) {
        val clearCode = 256
        val eoiCode = 257
        val block = ByteArray(255)
        var blockLen = 0
        var bitBuf = 0
        var bitCount = 0

        fun emitCode(code: Int) {
            bitBuf = bitBuf or (code shl bitCount)
            bitCount += 9
            while (bitCount >= 8) {
                block[blockLen++] = (bitBuf and 0xFF).toByte()
                bitBuf = bitBuf ushr 8
                bitCount -= 8
                if (blockLen == 254) {
                    out.write(blockLen)
                    out.write(block, 0, blockLen)
                    blockLen = 0
                }
            }
        }

        emitCode(clearCode)
        var sinceClear = 0
        for (b in data) {
            emitCode(b.toInt() and 0xFF)
            sinceClear++
            if (sinceClear >= 120) {
                emitCode(clearCode)
                sinceClear = 0
            }
        }
        emitCode(eoiCode)
        if (bitCount > 0) {
            block[blockLen++] = (bitBuf and 0xFF).toByte()
        }
        if (blockLen > 0) {
            out.write(blockLen)
            out.write(block, 0, blockLen)
        }
    }
}
