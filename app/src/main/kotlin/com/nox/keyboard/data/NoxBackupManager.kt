package com.nox.keyboard.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

/**
 * 100% Offline Local Backup & Restore (JSON) for Nox Keyboard:
 * Exports & restores Word Memory (personal dictionary + shortcuts),
 * Pinned Clipboard items, and Custom Theme colors.
 */
object NoxBackupManager {

    data class RestoreSummary(
        val wordsRestored: Int,
        val clipsRestored: Int
    )

    fun exportToUri(
        context: Context,
        uri: Uri,
        userDictStore: UserDictionaryStore,
        clipboardStore: ClipboardStore,
        settings: NoxSettings
    ): Result<Int> = runCatching {
        val root = JSONObject()
        root.put("app", "Nox Keyboard")
        root.put("formatVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val wordsArr = JSONArray()
        val words = userDictStore.getAllWords()
        words.forEach { w ->
            wordsArr.put(JSONObject().apply {
                put("word", w.word)
                put("shortcut", w.shortcut)
            })
        }
        root.put("words", wordsArr)

        val clipsArr = JSONArray()
        val pinnedClips = clipboardStore.getAllClips(retentionHours = 0).filter { it.pinned && it.clipType != ClipItemType.IMAGE }
        pinnedClips.forEach { c ->
            clipsArr.put(JSONObject().apply {
                put("text", c.text)
            })
        }
        root.put("pinnedClips", clipsArr)

        root.put("theme", JSONObject().apply {
            put("themeId", settings.themeId)
            put("customBgColor", settings.customBgColor)
            put("customKeyColor", settings.customKeyColor)
            put("customAccentColor", settings.customAccentColor)
        })

        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(root.toString(2).toByteArray(Charsets.UTF_8))
        } ?: error("Cannot open output stream")

        words.size + pinnedClips.size
    }

    fun importFromUri(
        context: Context,
        uri: Uri,
        userDictStore: UserDictionaryStore,
        clipboardStore: ClipboardStore
    ): Result<RestoreSummary> = runCatching {
        val jsonStr = context.contentResolver.openInputStream(uri)?.use { inp ->
            inp.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("Cannot read backup file")

        val root = JSONObject(jsonStr)
        var wordsCount = 0
        var clipsCount = 0

        val wordsArr = root.optJSONArray("words")
        if (wordsArr != null) {
            for (i in 0 until wordsArr.length()) {
                val obj = wordsArr.optJSONObject(i) ?: continue
                val word = obj.optString("word").trim()
                val shortcut = obj.optString("shortcut").trim()
                if (word.isNotEmpty()) {
                    userDictStore.addOrUpdate(word, shortcut)
                    wordsCount++
                }
            }
        }

        val clipsArr = root.optJSONArray("pinnedClips")
        if (clipsArr != null) {
            for (i in 0 until clipsArr.length()) {
                val obj = clipsArr.optJSONObject(i) ?: continue
                val text = obj.optString("text").trim()
                if (text.isNotEmpty()) {
                    val saved = clipboardStore.addClip(text)
                    if (saved != null && !saved.pinned) {
                        clipboardStore.togglePin(saved.id)
                    }
                    clipsCount++
                }
            }
        }

        RestoreSummary(wordsRestored = wordsCount, clipsRestored = clipsCount)
    }
}
