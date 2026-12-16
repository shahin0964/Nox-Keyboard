package com.nox.keyboard.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class TranslateLang(val code: String, val label: String)

object TranslateEngine {

    val languages: List<TranslateLang> = listOf(
        TranslateLang("bn", "বাংলা"),
        TranslateLang("en", "English"),
        TranslateLang("hi", "हिन्दी"),
        TranslateLang("ar", "العربية"),
        TranslateLang("ur", "اردو"),
        TranslateLang("es", "Español"),
        TranslateLang("fr", "Français"),
        TranslateLang("de", "Deutsch"),
        TranslateLang("ja", "日本語"),
        TranslateLang("ko", "한국어")
    )

    val sourceLanguages: List<TranslateLang> = listOf(
        TranslateLang("auto", "Detect")
    ) + languages

    private val offlineFallbackBnToEn = mapOf(
        "কেমন আছেন" to "How are you",
        "কেমন আছো" to "How are you",
        "ভালো আছি" to "I am fine",
        "ধন্যবাদ" to "Thank you",
        "আমি তোমাকে ভালোবাসি" to "I love you",
        "শুভ সকাল" to "Good morning",
        "শুভ রাত্রি" to "Good night",
        "ঠিক আছে" to "Okay"
    )

    private val offlineFallbackEnToBn = mapOf(
        "hello" to "হ্যালো",
        "how are you" to "কেমন আছেন",
        "i am fine" to "আমি ভালো আছি",
        "thank you" to "ধন্যবাদ",
        "good morning" to "শুভ সকাল",
        "good night" to "শুভ রাত্রি",
        "okay" to "ঠিক আছে"
    )

    suspend fun translate(text: String, sourceCode: String, targetCode: String): Result<String> =
        withContext(Dispatchers.IO) {
            val clean = text.trim()
            if (clean.isEmpty()) return@withContext Result.success("")
            if (sourceCode == targetCode) return@withContext Result.success(clean)

            runCatching {
                val encoded = URLEncoder.encode(clean, "UTF-8")
                val urlStr =
                    "https://translate.googleapis.com/translate_a/single?client=gtx&sl=$sourceCode&tl=$targetCode&dt=t&q=$encoded"
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5000
                    readTimeout = 5000
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) error("HTTP $code")
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val root = JSONArray(body)
                    val segments = root.getJSONArray(0)
                    val sb = StringBuilder()
                    for (i in 0 until segments.length()) {
                        val seg = segments.optJSONArray(i)
                        if (seg != null && !seg.isNull(0)) {
                            sb.append(seg.getString(0))
                        }
                    }
                    sb.toString().ifBlank { clean }
                } finally {
                    conn.disconnect()
                }
            }.recoverCatching { err ->
                // Offline fallback for common everyday phrases
                val lower = clean.lowercase()
                if (targetCode == "en") {
                    offlineFallbackBnToEn[clean] ?: throw err
                } else if (targetCode == "bn") {
                    offlineFallbackEnToBn[lower] ?: throw err
                } else {
                    throw err
                }
            }
        }
}
