package com.nox.keyboard.engine

import com.nox.keyboard.data.KeyboardLayoutId
import com.nox.keyboard.data.UserDictionaryStore

class SuggestionEngine(private val userStore: UserDictionaryStore?) {

    fun getSuggestions(
        composingRaw: String,
        previousWord: String,
        layoutId: KeyboardLayoutId,
        allowNextWord: Boolean
    ): List<String> {
        if (composingRaw.isEmpty()) {
            return if (allowNextWord && previousWord.isNotBlank()) {
                OfflineDictionary.predictNextWord(previousWord, layoutId.isBengali).take(4)
            } else {
                emptyList()
            }
        }

        val results = LinkedHashSet<String>()

        // 1. User-defined text shortcut expansion
        userStore?.findShortcutExpansion(composingRaw)?.let { results.add(it) }

        // 2. Layout-specific candidates
        when (layoutId) {
            KeyboardLayoutId.BN_AVRO -> {
                val phonetic = AvroPhoneticEngine.getCandidates(composingRaw, 5)
                phonetic.forEach { cand ->
                    results.add(cand)
                    if (cand != composingRaw) {
                        OfflineDictionary.searchBengali(cand, 2).forEach { results.add(it) }
                    }
                }
                userStore?.searchPrefix(composingRaw, 2)?.forEach { results.add(it) }
                phonetic.firstOrNull()?.let { primary ->
                    userStore?.searchPrefix(primary, 2)?.forEach { results.add(it) }
                }
            }
            KeyboardLayoutId.BN_PROBHAT, KeyboardLayoutId.BN_JATIYO -> {
                results.add(composingRaw)
                userStore?.searchPrefix(composingRaw, 3)?.forEach { results.add(it) }
                OfflineDictionary.searchBengali(composingRaw, 4).forEach { results.add(it) }
            }
            KeyboardLayoutId.ENGLISH -> {
                val isCapitalized = composingRaw.firstOrNull()?.isUpperCase() == true
                val isAllCaps = composingRaw.length > 1 && composingRaw.all { it.isUpperCase() }
                userStore?.searchPrefix(composingRaw, 2)?.forEach { results.add(it) }
                OfflineDictionary.searchEnglish(composingRaw, 4).forEach { w ->
                    val formatted = when {
                        isAllCaps -> w.uppercase()
                        isCapitalized -> w.replaceFirstChar { it.uppercase() }
                        else -> w
                    }
                    results.add(formatted)
                }
                if (results.isEmpty()) results.add(composingRaw)
            }
        }

        return results.take(4)
    }
}
