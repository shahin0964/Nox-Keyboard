package com.nox.keyboard.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.nox.keyboard.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class GifItem(
    val id: String,
    val title: String,
    val previewStillUrl: String,
    val gifUrl: String
)

/**
 * Real GIPHY v1 API client using inbuilt BuildConfig.GIPHY_API_KEY (injected via GitHub Secrets).
 * Fetches trending and categorized GIFs, thumbnails, and downloads selected .gif for commitContent().
 */
object GiphyClient {

    val categories: List<Pair<String, String>> = listOf(
        "🔥 Trending" to "",
        "😂 Funny" to "funny",
        "❤️ Love" to "love",
        "🇧🇩 Bangla" to "bangladesh",
        "👋 Hi" to "hello",
        "👏 Clap" to "clap",
        "😢 Sad" to "sad",
        "💃 Dance" to "dance",
        "😮 Wow" to "wow",
        "🎉 Party" to "congrats"
    )

    suspend fun fetchGifs(query: String, limit: Int = 16): Result<List<GifItem>> =
        withContext(Dispatchers.IO) {
            val key = BuildConfig.GIPHY_API_KEY
            if (key.isBlank()) return@withContext Result.failure(IllegalStateException("GIF API key unavailable"))

            runCatching {
                val urlStr = if (query.isBlank()) {
                    "https://api.giphy.com/v1/gifs/trending?api_key=$key&limit=$limit&rating=g"
                } else {
                    val q = URLEncoder.encode(query, "UTF-8")
                    "https://api.giphy.com/v1/gifs/search?api_key=$key&q=$q&limit=$limit&rating=g"
                }
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6000
                    readTimeout = 6000
                }
                try {
                    if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val data = JSONObject(body).optJSONArray("data") ?: return@runCatching emptyList()
                    val out = ArrayList<GifItem>(data.length())
                    for (i in 0 until data.length()) {
                        val obj = data.optJSONObject(i) ?: continue
                        val id = obj.optString("id")
                        val title = obj.optString("title", "GIF")
                        val images = obj.optJSONObject("images") ?: continue
                        val fixed = images.optJSONObject("fixed_width_small") ?: images.optJSONObject("fixed_width") ?: continue
                        val still = images.optJSONObject("fixed_width_small_still") ?: fixed
                        val gifUrl = fixed.optString("url")
                        val stillUrl = still.optString("url", gifUrl)
                        if (gifUrl.isNotBlank()) {
                            out.add(GifItem(id, title, stillUrl, gifUrl))
                        }
                    }
                    out
                } finally {
                    conn.disconnect()
                }
            }
        }

    suspend fun loadThumbnail(urlStr: String): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
            }
            try {
                conn.inputStream.use { BitmapFactory.decodeStream(it) }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    suspend fun downloadGifToCache(context: Context, item: GifItem): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.cacheDir, "nox_media").apply { mkdirs() }
                val file = File(dir, "giphy_${item.id}.gif")
                if (file.exists() && file.length() > 500L) return@runCatching file
                val conn = (URL(item.gifUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                }
                try {
                    conn.inputStream.use { input ->
                        FileOutputStream(file).use { output -> input.copyTo(output) }
                    }
                } finally {
                    conn.disconnect()
                }
                file
            }
        }
}
