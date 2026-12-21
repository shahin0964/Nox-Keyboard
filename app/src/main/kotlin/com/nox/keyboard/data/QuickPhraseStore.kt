package com.nox.keyboard.data

import android.content.Context
import org.json.JSONArray

/**
 * Saved texts the user sends again and again (shop replies, bKash number, address…).
 * Shared by the app (manage) and the keyboard (one-tap insert). Stored locally only.
 */
object QuickPhraseStore {

    private const val PREFS = "nox_quick_phrases"
    private const val KEY = "phrases_json"
    private const val MAX = 60

    private val defaults = listOf(
        "আসসালামু আলাইকুম 🙏",
        "ধন্যবাদ, আবার আসবেন 😊",
        "একটু পরে কল দিচ্ছি 📞",
        "Thank you! I'll get back to you soon.",
        "On my way 🚗"
    )

    fun getAll(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY, null) ?: return defaults
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(defaults)
    }

    private fun save(context: Context, list: List<String>) {
        val arr = JSONArray()
        list.take(MAX).forEach { arr.put(it) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    fun add(context: Context, text: String): Boolean {
        val clean = text.trim()
        if (clean.isEmpty()) return false
        val list = getAll(context).toMutableList()
        list.remove(clean)
        list.add(0, clean)
        save(context, list)
        return true
    }

    fun remove(context: Context, text: String) {
        save(context, getAll(context).filter { it != text })
    }

    fun moveToTop(context: Context, text: String) {
        val list = getAll(context).toMutableList()
        if (list.remove(text)) {
            list.add(0, text)
            save(context, list)
        }
    }
}
