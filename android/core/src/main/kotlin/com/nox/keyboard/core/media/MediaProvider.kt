package com.nox.keyboard.core.media

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.ConnectionSpec
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

enum class MediaKind(val mimeType: String) {
    GIF("image/gif"),
    STICKER("image/webp"),
}

data class MediaItem(
    val id: String,
    val title: String,
    val kind: MediaKind,
    val previewUrl: String,
    val contentUrl: String,
    val mimeType: String = kind.mimeType,
    val providerName: String,
)

data class MediaPrivacyConfig(
    /**
     * Online GIF/Sticker search is opt-in (disabled by default for privacy).
     */
    val onlineMediaEnabled: Boolean = false,
    val providerId: String = TenorMediaProvider.PROVIDER_ID,
    val apiKey: String = "",
    val contentFilter: String = "high",
)

sealed interface MediaResult {
    data class Success(val items: List<MediaItem>) : MediaResult
    data object DisabledByPrivacy : MediaResult
    data object ProviderNotConfigured : MediaResult
    data class NetworkError(val message: String) : MediaResult
}

/**
 * Provider abstraction for GIF and Sticker search/browsing.
 * Never fabricates fake GIFs or fake stickers when offline or unconfigured.
 */
interface MediaProvider {
    val providerId: String
    val displayName: String
    val attributionText: String

    suspend fun search(
        query: String,
        kind: MediaKind,
        config: MediaPrivacyConfig,
        limit: Int = 20,
    ): MediaResult

    suspend fun featured(
        kind: MediaKind,
        config: MediaPrivacyConfig,
        limit: Int = 20,
    ): MediaResult
}

/**
 * Real Tenor v2 REST API implementation (`https://tenor.googleapis.com/v2/`).
 * Requires explicit user opt-in and a valid Tenor API key.
 */
class TenorMediaProvider(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build(),
) : MediaProvider {

    override val providerId: String = PROVIDER_ID
    override val displayName: String = "Tenor"
    override val attributionText: String = "Powered by Tenor"

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun search(
        query: String,
        kind: MediaKind,
        config: MediaPrivacyConfig,
        limit: Int,
    ): MediaResult {
        if (!config.onlineMediaEnabled) return MediaResult.DisabledByPrivacy
        if (config.apiKey.isBlank()) return MediaResult.ProviderNotConfigured

        val urlBuilder = "$BASE_URL/search".toHttpUrl().newBuilder()
            .addQueryParameter("key", config.apiKey)
            .addQueryParameter("client_key", "com.nox.keyboard")
            .addQueryParameter("q", query.trim())
            .addQueryParameter("limit", limit.coerceIn(1, 30).toString())
            .addQueryParameter("contentfilter", config.contentFilter)
            .addQueryParameter("media_filter", if (kind == MediaKind.STICKER) "webp_transparent,tinygif" else "gif,tinygif")

        if (kind == MediaKind.STICKER) {
            urlBuilder.addQueryParameter("searchfilter", "sticker")
        }

        return executeRequest(urlBuilder.build().toString(), kind)
    }

    override suspend fun featured(
        kind: MediaKind,
        config: MediaPrivacyConfig,
        limit: Int,
    ): MediaResult {
        if (!config.onlineMediaEnabled) return MediaResult.DisabledByPrivacy
        if (config.apiKey.isBlank()) return MediaResult.ProviderNotConfigured

        val urlBuilder = "$BASE_URL/featured".toHttpUrl().newBuilder()
            .addQueryParameter("key", config.apiKey)
            .addQueryParameter("client_key", "com.nox.keyboard")
            .addQueryParameter("limit", limit.coerceIn(1, 30).toString())
            .addQueryParameter("contentfilter", config.contentFilter)
            .addQueryParameter("media_filter", if (kind == MediaKind.STICKER) "webp_transparent,tinygif" else "gif,tinygif")

        if (kind == MediaKind.STICKER) {
            urlBuilder.addQueryParameter("searchfilter", "sticker")
        }

        return executeRequest(urlBuilder.build().toString(), kind)
    }

    private suspend fun executeRequest(url: String, kind: MediaKind): MediaResult =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext MediaResult.NetworkError("Media service returned HTTP ${response.code}.")
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) {
                        return@withContext MediaResult.Success(emptyList())
                    }
                    val parsed = json.decodeFromString<TenorResponse>(body)
                    val items = parsed.results.mapNotNull { entry ->
                        val formats = entry.mediaFormats
                        val content = if (kind == MediaKind.STICKER) {
                            formats["webp_transparent"] ?: formats["gif"]
                        } else {
                            formats["gif"] ?: formats["tinygif"]
                        } ?: return@mapNotNull null
                        val preview = formats["tinygif"] ?: content
                        MediaItem(
                            id = entry.id,
                            title = entry.contentDescription.ifBlank { entry.title },
                            kind = kind,
                            previewUrl = preview.url,
                            contentUrl = content.url,
                            mimeType = kind.mimeType,
                            providerName = displayName,
                        )
                    }
                    MediaResult.Success(items)
                }
            } catch (_: IOException) {
                MediaResult.NetworkError("Network unavailable. Emoji & Kaomoji remain available offline.")
            } catch (_: Exception) {
                MediaResult.NetworkError("Unable to parse media response from $displayName.")
            }
        }

    @Serializable
    private data class TenorResponse(
        val results: List<TenorResultItem> = emptyList(),
    )

    @Serializable
    private data class TenorResultItem(
        val id: String = "",
        val title: String = "",
        @SerialName("content_description")
        val contentDescription: String = "",
        @SerialName("media_formats")
        val mediaFormats: Map<String, TenorMediaFormat> = emptyMap(),
    )

    @Serializable
    private data class TenorMediaFormat(
        val url: String = "",
    )

    companion object {
        const val PROVIDER_ID: String = "tenor_v2"
        private const val BASE_URL: String = "https://tenor.googleapis.com/v2"
    }
}

class MediaHistoryStore(
    private val maxRecent: Int = 24,
) {
    private val recentItems = ArrayDeque<MediaItem>()

    fun recordUsed(item: MediaItem) {
        recentItems.removeAll { it.id == item.id && it.kind == item.kind }
        recentItems.addFirst(item)
        while (recentItems.size > maxRecent) {
            recentItems.removeLast()
        }
    }

    fun recentByKind(kind: MediaKind): List<MediaItem> =
        recentItems.filter { it.kind == kind }

    fun allRecent(): List<MediaItem> = recentItems.toList()
}
