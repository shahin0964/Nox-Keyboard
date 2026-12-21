package com.nox.keyboard.engine

import android.content.ClipDescription
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.util.LruCache
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

data class BanglaStickerItem(
    val id: String,
    val titleBn: String,
    val emoji: String,
    val color: Int,
    val category: String,
    val fallbackText: String
)

enum class StickerFormat(val mime: String, val ext: String) {
    /** WhatsApp's own sticker type — arrives as a real sticker, not a photo. */
    WA_STICKER("image/webp.wasticker", "webp"),
    PNG("image/png", "png"),
    WEBP("image/webp", "webp")
}

/**
 * Real die-cut Bangla stickers (v1.0.15), drawn 100% offline:
 * transparent 512×512 canvas, big emoji with a white sticker outline + soft shadow,
 * and bold Bangla text with a thick white border — like WhatsApp / Gboard stickers.
 *
 * Sent with commitContent as `image/webp.wasticker` where the app supports it (WhatsApp → real
 * sticker), otherwise as a transparent PNG/WebP image. Apps without image support get text.
 */
object BanglaStickerEngine {

    const val SIZE = 512
    private const val CACHE_VERSION = "v2"

    val categories: List<String> = listOf("সব", "শুভেচ্ছা", "দোয়া", "মজা", "ভালোবাসা", "রিপ্লাই")

    private fun s(id: String, title: String, emoji: String, color: Long, cat: String) =
        BanglaStickerItem(id, title, emoji, color.toInt(), cat, "$title $emoji")

    val stickers: List<BanglaStickerItem> = listOf(
        // শুভেচ্ছা
        s("salam", "আসসালামু আলাইকুম", "🤲", 0xFF0EA5E9, "শুভেচ্ছা"),
        s("kemon", "কেমন আছো?", "😊", 0xFF8B5CF6, "শুভেচ্ছা"),
        s("morning", "শুভ সকাল", "☀️", 0xFFF59E0B, "শুভেচ্ছা"),
        s("night", "শুভ রাত্রি", "🌙", 0xFF6366F1, "শুভেচ্ছা"),
        s("bday", "শুভ জন্মদিন", "🎂", 0xFFEC4899, "শুভেচ্ছা"),
        s("eid", "ঈদ মোবারক", "🌙", 0xFF16A34A, "শুভেচ্ছা"),
        s("puja", "শুভ পূজা", "🪔", 0xFFF97316, "শুভেচ্ছা"),
        s("noboborsho", "শুভ নববর্ষ", "🎉", 0xFFDC2626, "শুভেচ্ছা"),
        s("congrats", "অভিনন্দন!", "🥳", 0xFFD946EF, "শুভেচ্ছা"),
        s("welcome", "স্বাগতম", "🌸", 0xFFDB2777, "শুভেচ্ছা"),
        // দোয়া
        s("mashaallah", "মাশাআল্লাহ", "🌟", 0xFF059669, "দোয়া"),
        s("inshallah", "ইনশাআল্লাহ", "💚", 0xFF16A34A, "দোয়া"),
        s("alhamdulillah", "আলহামদুলিল্লাহ", "🤲", 0xFF0D9488, "দোয়া"),
        s("ameen", "আমিন", "🙏", 0xFF0284C7, "দোয়া"),
        s("jazakallah", "জাযাকাল্লাহ", "💐", 0xFF7C3AED, "দোয়া"),
        s("subhanallah", "সুবহানাল্লাহ", "✨", 0xFF0891B2, "দোয়া"),
        // মজা
        s("haha", "হাহাহা!", "😂", 0xFFF59E0B, "মজা"),
        s("ki_bolo", "কি বলো!", "😳", 0xFFEF4444, "মজা"),
        s("dhur", "ধুর!", "😤", 0xFFE11D48, "মজা"),
        s("pagol", "পাগল নাকি?", "🤪", 0xFFA855F7, "মজা"),
        s("khabo", "খিদা লাগছে", "🍛", 0xFFEA580C, "মজা"),
        s("ghum", "ঘুম পাইছে", "😴", 0xFF3B82F6, "মজা"),
        s("oops", "ওহ্ নো!", "🙈", 0xFFF43F5E, "মজা"),
        s("joss", "জোস!", "🔥", 0xFFF97316, "মজা"),
        s("boss", "বস!", "😎", 0xFF2563EB, "মজা"),
        s("ufff", "উফফ!", "🥵", 0xFFDC2626, "মজা"),
        // ভালোবাসা
        s("love", "ভালোবাসি", "❤️", 0xFFE11D48, "ভালোবাসা"),
        s("miss", "মিস করছি", "🥺", 0xFFEC4899, "ভালোবাসা"),
        s("jaan", "জান", "😘", 0xFFDB2777, "ভালোবাসা"),
        s("sorry", "সরি!", "🥹", 0xFF8B5CF6, "ভালোবাসা"),
        s("hug", "জড়িয়ে ধরো", "🤗", 0xFFF472B6, "ভালোবাসা"),
        s("cute", "কিউট!", "🥰", 0xFFF43F5E, "ভালোবাসা"),
        // রিপ্লাই
        s("valo", "ভালো আছি", "😄", 0xFF10B981, "রিপ্লাই"),
        s("thanks", "ধন্যবাদ!", "🙏", 0xFF6366F1, "রিপ্লাই"),
        s("ok", "ওকে বস!", "👍", 0xFF14B8A6, "রিপ্লাই"),
        s("khobor", "কী খবর?", "🤔", 0xFF7C3AED, "রিপ্লাই"),
        s("aschi", "আসছি!", "🏃", 0xFF22C55E, "রিপ্লাই"),
        s("wait", "একটু দাঁড়াও", "✋", 0xFFF59E0B, "রিপ্লাই"),
        s("busy", "ব্যস্ত আছি", "💼", 0xFF475569, "রিপ্লাই"),
        s("call", "কল দাও", "📞", 0xFF0EA5E9, "রিপ্লাই"),
        s("thik", "ঠিক আছে", "👌", 0xFF16A34A, "রিপ্লাই"),
        s("na", "না!", "🙅", 0xFFDC2626, "রিপ্লাই"),
        s("bye", "টাটা বাই!", "👋", 0xFF3B82F6, "রিপ্লাই"),
        s("wow", "ওয়াও!", "🤩", 0xFFEAB308, "রিপ্লাই")
    )

    fun stickersFor(category: String): List<BanglaStickerItem> =
        if (category == categories.first()) stickers else stickers.filter { it.category == category }

    /** Picks the best image type the current text field accepts, or null if it accepts none. */
    fun pickFormat(supportedMimeTypes: Array<String>): StickerFormat? {
        if (supportedMimeTypes.any { it.equals(StickerFormat.WA_STICKER.mime, ignoreCase = true) }) {
            return StickerFormat.WA_STICKER
        }
        fun accepts(mime: String) = supportedMimeTypes.any { pattern ->
            runCatching { ClipDescription.compareMimeTypes(mime, pattern) }.getOrDefault(false)
        }
        return when {
            accepts(StickerFormat.PNG.mime) -> StickerFormat.PNG
            accepts(StickerFormat.WEBP.mime) -> StickerFormat.WEBP
            else -> null
        }
    }

    fun getOrCreateStickerFile(context: Context, item: BanglaStickerItem, format: StickerFormat): File {
        val dir = File(context.cacheDir, "nox_media").apply { mkdirs() }
        val suffix = if (format == StickerFormat.WA_STICKER) "wa" else "img"
        val file = File(dir, "stk_${CACHE_VERSION}_${item.id}_$suffix.${format.ext}")
        if (file.exists() && file.length() > 1_000L) return file

        val bmp = render(item, SIZE)
        val bytes = try {
            when (format) {
                StickerFormat.PNG -> compress(bmp, Bitmap.CompressFormat.PNG, 100)
                StickerFormat.WA_STICKER, StickerFormat.WEBP -> {
                    // WhatsApp stickers must stay under 100 KB
                    var q = 85
                    var out = compressWebp(bmp, q)
                    while (out.size > 95_000 && q > 40) {
                        q -= 15
                        out = compressWebp(bmp, q)
                    }
                    out
                }
            }
        } finally {
            bmp.recycle()
        }
        file.writeBytes(bytes)
        return file
    }

    /** Writes one of the user's own stickers (PNG file) in the format the current app accepts. */
    fun exportUserSticker(context: Context, source: File, format: StickerFormat): File? = runCatching {
        val dir = File(context.cacheDir, "nox_media").apply { mkdirs() }
        val out = File(dir, "my_${source.nameWithoutExtension}_${format.name.lowercase()}.${format.ext}")
        if (out.exists() && out.length() > 1_000L && out.lastModified() >= source.lastModified()) return@runCatching out
        val decoded = android.graphics.BitmapFactory.decodeFile(source.absolutePath) ?: return@runCatching null
        val bmp = if (decoded.width != SIZE || decoded.height != SIZE) {
            Bitmap.createScaledBitmap(decoded, SIZE, SIZE, true).also { if (it != decoded) decoded.recycle() }
        } else decoded
        val bytes = try {
            when (format) {
                StickerFormat.PNG -> compress(bmp, Bitmap.CompressFormat.PNG, 100)
                StickerFormat.WA_STICKER, StickerFormat.WEBP -> {
                    var q = 85
                    var data = compressWebp(bmp, q)
                    while (data.size > 95_000 && q > 30) {
                        q -= 15
                        data = compressWebp(bmp, q)
                    }
                    data
                }
            }
        } finally {
            bmp.recycle()
        }
        out.writeBytes(bytes)
        out
    }.getOrNull()

    private fun compress(bmp: Bitmap, fmt: Bitmap.CompressFormat, quality: Int): ByteArray =
        ByteArrayOutputStream().use { bos ->
            bmp.compress(fmt, quality, bos)
            bos.toByteArray()
        }

    private fun compressWebp(bmp: Bitmap, quality: Int): ByteArray {
        val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        return compress(bmp, fmt, quality)
    }

    // ---------- Preview cache for the keyboard panel ----------
    private val previewCache = object : LruCache<String, Bitmap>(6 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun cachedPreview(item: BanglaStickerItem, sizePx: Int): Bitmap? = previewCache.get("${item.id}@$sizePx")

    fun preview(item: BanglaStickerItem, sizePx: Int): Bitmap {
        val key = "${item.id}@$sizePx"
        val cached: Bitmap? = previewCache.get(key)
        if (cached != null) return cached
        val bmp = render(item, sizePx)
        previewCache.put(key, bmp)
        return bmp
    }

    // ---------- Drawing ----------
    private fun darken(color: Int, f: Float): Int = Color.rgb(
        (Color.red(color) * f).toInt().coerceIn(0, 255),
        (Color.green(color) * f).toInt().coerceIn(0, 255),
        (Color.blue(color) * f).toInt().coerceIn(0, 255)
    )

    private fun lighten(color: Int, f: Float): Int = Color.rgb(
        (Color.red(color) + (255 - Color.red(color)) * f).toInt().coerceIn(0, 255),
        (Color.green(color) + (255 - Color.green(color)) * f).toInt().coerceIn(0, 255),
        (Color.blue(color) + (255 - Color.blue(color)) * f).toInt().coerceIn(0, 255)
    )

    /** Splits long phrases into two balanced lines. */
    private fun wrap(text: String, paint: Paint, maxW: Float): List<String> {
        if (paint.measureText(text) <= maxW || !text.contains(' ')) return listOf(text)
        val words = text.split(' ')
        var best = listOf(text)
        var bestWidth = Float.MAX_VALUE
        for (i in 1 until words.size) {
            val a = words.subList(0, i).joinToString(" ")
            val b = words.subList(i, words.size).joinToString(" ")
            val w = maxOf(paint.measureText(a), paint.measureText(b))
            if (w < bestWidth) {
                bestWidth = w
                best = listOf(a, b)
            }
        }
        return best
    }

    fun render(item: BanglaStickerItem, sizePx: Int): Bitmap {
        val size = sizePx.coerceAtLeast(64)
        val sz = size.toFloat()
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val outline = sz * 0.028f

        canvas.save()
        canvas.rotate(-5f, sz / 2f, sz / 2f)

        // ---- Emoji with white die-cut outline + soft drop shadow ----
        val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = sz * 0.40f
        }
        val emojiY = sz * 0.47f
        val emojiX = sz * 0.5f
        val shadowPaint = Paint(emojiPaint).apply {
            colorFilter = PorterDuffColorFilter(0x55000000, PorterDuff.Mode.SRC_IN)
        }
        canvas.drawText(item.emoji, emojiX + outline * 0.6f, emojiY + outline * 1.4f, shadowPaint)
        val whitePaint = Paint(emojiPaint).apply {
            colorFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)
        }
        val steps = 16
        for (i in 0 until steps) {
            val a = (i * 2.0 * Math.PI / steps)
            canvas.drawText(
                item.emoji,
                emojiX + (cos(a) * outline).toFloat(),
                emojiY + (sin(a) * outline).toFloat(),
                whitePaint
            )
        }
        canvas.drawText(item.emoji, emojiX, emojiY, emojiPaint)

        // ---- Bangla text: thick white border, dark rim, colorful gradient fill ----
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = sz * 0.17f
        }
        val maxW = sz * 0.86f
        var lines = wrap(item.titleBn, textPaint, maxW)
        while (lines.maxOf { textPaint.measureText(it) } > maxW && textPaint.textSize > sz * 0.08f) {
            textPaint.textSize *= 0.92f
            lines = wrap(item.titleBn, textPaint, maxW)
        }
        val lineH = textPaint.textSize * 1.12f
        val blockTop = sz * 0.62f
        val baseFirst = blockTop + textPaint.textSize * 0.82f - if (lines.size > 1) lineH * 0.35f else 0f

        lines.forEachIndexed { idx, line ->
            val y = baseFirst + idx * lineH
            // Shadow + white sticker border
            val border = Paint(textPaint).apply {
                style = Paint.Style.STROKE
                strokeJoin = Paint.Join.ROUND
                strokeWidth = textPaint.textSize * 0.34f
                color = Color.WHITE
                setShadowLayer(sz * 0.012f, 0f, sz * 0.008f, 0x66000000)
            }
            canvas.drawText(line, sz / 2f, y, border)
            // Dark rim for crisp edges
            val rim = Paint(textPaint).apply {
                style = Paint.Style.STROKE
                strokeJoin = Paint.Join.ROUND
                strokeWidth = textPaint.textSize * 0.10f
                color = darken(item.color, 0.45f)
            }
            canvas.drawText(line, sz / 2f, y, rim)
            // Gradient fill
            val fill = Paint(textPaint).apply {
                style = Paint.Style.FILL
                shader = LinearGradient(
                    0f, y - textPaint.textSize, 0f, y,
                    lighten(item.color, 0.25f), darken(item.color, 0.85f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawText(line, sz / 2f, y, fill)
        }
        canvas.restore()
        return bmp
    }
}
