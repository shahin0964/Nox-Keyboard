package com.nox.keyboard.engine

import android.content.Context

/**
 * Remembers which Bangla word you picked for a Banglish spelling (v1.1.0).
 * Example: you type "valobasa" and tap "ভালোবাসা" in the suggestion bar → next time
 * "valobasa" gives ভালোবাসা directly. Stored only on this phone.
 */
object BanglishLearner {

    private const val PREFS = "nox_banglish_learned"
    private const val MAX_ENTRIES = 800

    @Volatile private var cache: MutableMap<String, String>? = null
    @Volatile private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val loaded = HashMap<String, String>()
            prefs.all.forEach { (k, v) -> if (v is String) loaded[k] = v }
            cache = loaded
        }
    }

    fun lookup(raw: String): String? {
        val key = raw.trim().lowercase()
        if (key.isEmpty()) return null
        return cache?.get(key)
    }

    fun learn(raw: String, chosen: String) {
        val key = raw.trim().lowercase()
        val value = chosen.trim()
        if (key.length < 2 || value.isEmpty() || key == value.lowercase()) return
        if (value.none { it in '\u0980'..'\u09FF' }) return // only remember Bangla picks
        val map = cache ?: HashMap<String, String>().also { cache = it }
        if (map[key] == value) return
        map[key] = value
        val ctx = appContext ?: return
        runCatching {
            val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val editor = prefs.edit()
            if (map.size > MAX_ENTRIES) {
                editor.clear()
                map.entries.toList().takeLast(MAX_ENTRIES / 2).forEach { editor.putString(it.key, it.value) }
            } else {
                editor.putString(key, value)
            }
            editor.apply()
        }
    }

    fun forget(raw: String) {
        val key = raw.trim().lowercase()
        cache?.remove(key)
        appContext?.let { ctx ->
            runCatching { ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(key).apply() }
        }
    }

    fun clearAll() {
        cache?.clear()
        appContext?.let { ctx ->
            runCatching { ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply() }
        }
    }
}
