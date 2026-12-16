package com.nox.keyboard.data

import android.content.Context
import android.graphics.Color
import android.provider.Settings
import com.nox.keyboard.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class CloudThemeEntry(
    val palette: NoxThemePalette,
    val isPro: Boolean
)

data class AppNoticeBanner(
    val enabled: Boolean,
    val title: String,
    val message: String
)

data class CloudConfigSnapshot(
    val themes: List<CloudThemeEntry>,
    val notice: AppNoticeBanner
)

/**
 * Syncs live Cloud Themes, App Notices, and Pro Redeem Codes from the
 * private Vercel Admin Panel API — cached locally so everything works offline too!
 */
object CloudThemeRepository {

    private const val PREFS_NAME = "nox_cloud_cache"
    private const val KEY_CONFIG_JSON = "config_json"
    private const val KEY_PRO_ACTIVE = "pro_active"
    private const val KEY_PRO_PLAN = "pro_plan"
    private const val KEY_PRO_EXPIRES_AT = "pro_expires_at"

    private fun baseUrl(): String {
        return runCatching {
            val field = BuildConfig::class.java.getField("CLOUD_API_URL")
            (field.get(null) as? String)?.trimEnd('/').orEmpty()
        }.getOrDefault("")
    }

    fun isConfigured(): Boolean = baseUrl().startsWith("https://")

    fun getDeviceId(context: Context): String {
        return runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty().ifBlank { "nox-device" }
    }

    fun isProUnlocked(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_PRO_ACTIVE, false)) return false
        val expiresAt = prefs.getLong(KEY_PRO_EXPIRES_AT, 0L)
        if (expiresAt == 0L) return true // Lifetime
        return System.currentTimeMillis() < expiresAt
    }

    fun getProPlanLabel(context: Context): String {
        if (!isProUnlocked(context)) return "Free"
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return when (prefs.getString(KEY_PRO_PLAN, "")) {
            "lifetime" -> "Pro Lifetime"
            "yearly" -> "Pro Yearly"
            else -> "Pro Monthly"
        }
    }

    fun loadCachedConfig(context: Context): CloudConfigSnapshot {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CONFIG_JSON, "").orEmpty()
        if (raw.isBlank()) {
            return CloudConfigSnapshot(emptyList(), AppNoticeBanner(false, "", ""))
        }
        return parseConfig(raw)
    }

    fun findCachedThemeById(context: Context, themeId: String): NoxThemePalette? {
        return loadCachedConfig(context).themes.firstOrNull { it.palette.id == themeId }?.palette
    }

    suspend fun syncFromCloud(context: Context): Result<CloudConfigSnapshot> = withContext(Dispatchers.IO) {
        val apiBase = baseUrl()
        if (!apiBase.startsWith("https://")) {
            return@withContext Result.success(loadCachedConfig(context))
        }
        runCatching {
            val conn = (URL("$apiBase/api/public/config").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
            }
            val body = try {
                if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CONFIG_JSON, body)
                .apply()
            parseConfig(body)
        }
    }

    suspend fun redeemProCode(context: Context, code: String): Result<String> = withContext(Dispatchers.IO) {
        val apiBase = baseUrl()
        if (!apiBase.startsWith("https://")) {
            return@withContext Result.failure(IllegalStateException("Cloud Admin URL not configured yet"))
        }
        runCatching {
            val payload = JSONObject().apply {
                put("code", code.trim().uppercase())
                put("deviceId", getDeviceId(context))
            }.toString()
            val conn = (URL("$apiBase/api/public/redeem").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("Content-Type", "application/json")
            }
            val body = try {
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
                val txt = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (conn.responseCode !in 200..299) {
                    val errMsg = runCatching { JSONObject(txt).optString("error") }.getOrNull().orEmpty()
                    error(errMsg.ifBlank { "Invalid or expired code" })
                }
                txt
            } finally {
                conn.disconnect()
            }
            val json = JSONObject(body)
            val plan = json.optString("plan", "monthly")
            val expiresAt = json.optLong("expiresAt", 0L)
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_PRO_ACTIVE, true)
                .putString(KEY_PRO_PLAN, plan)
                .putLong(KEY_PRO_EXPIRES_AT, expiresAt)
                .apply()
            "Pro activated ($plan)!"
        }
    }

    private fun parseConfig(raw: String): CloudConfigSnapshot {
        return runCatching {
            val root = JSONObject(raw)
            val themesArr = root.optJSONArray("themes") ?: JSONArray()
            val list = mutableListOf<CloudThemeEntry>()
            for (i in 0 until themesArr.length()) {
                val o = themesArr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val name = o.optString("name").trim()
                if (id.isEmpty() || name.isEmpty()) continue
                val bg = parseHex(o.optString("keyboardBg"), 0xFF0B1024.toInt())
                val top = parseHex(o.optString("topBarBg"), bg)
                val key = parseHex(o.optString("keyBg"), 0xFF1D274D.toInt())
                val press = parseHex(o.optString("keyPressedBg"), 0xFF3B82F6.toInt())
                val func = parseHex(o.optString("functionalKeyBg"), key)
                val act = parseHex(o.optString("actionKeyBg"), 0xFF06B6D4.toInt())
                val actTxt = parseHex(o.optString("actionKeyText"), Color.WHITE)
                val txt = parseHex(o.optString("keyText"), Color.WHITE)
                val hint = parseHex(o.optString("hintText"), 0xFF93C5FD.toInt())
                val div = parseHex(o.optString("dividerColor"), act)
                val anim = o.optString("animatedStyle", "").ifBlank { null }
                val palette = NoxThemePalette(
                    id = id,
                    name = name,
                    keyboardBg = bg,
                    topBarBg = top,
                    keyBg = key,
                    keyPressedBg = press,
                    functionalKeyBg = func,
                    actionKeyBg = act,
                    actionKeyText = actTxt,
                    keyText = txt,
                    hintText = hint,
                    dividerColor = div,
                    popupBg = press,
                    popupText = txt,
                    suggestionPrimaryBg = func,
                    isDark = o.optBoolean("isDark", true),
                    animatedStyle = anim,
                    is3d = o.optBoolean("is3d", true),
                    isPure3dGlossy = o.optBoolean("isPure3dGlossy", true)
                )
                list.add(CloudThemeEntry(palette = palette, isPro = o.optBoolean("isPro", false)))
            }
            val n = root.optJSONObject("notice")
            val notice = if (n != null) {
                AppNoticeBanner(
                    enabled = n.optBoolean("enabled", false),
                    title = n.optString("title", ""),
                    message = n.optString("message", "")
                )
            } else {
                AppNoticeBanner(false, "", "")
            }
            CloudConfigSnapshot(list, notice)
        }.getOrElse {
            CloudConfigSnapshot(emptyList(), AppNoticeBanner(false, "", ""))
        }
    }

    private fun parseHex(hex: String?, fallback: Int): Int {
        if (hex.isNullOrBlank()) return fallback
        return runCatching { Color.parseColor(hex.trim()) }.getOrDefault(fallback)
    }
}
