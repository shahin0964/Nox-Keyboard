package com.nox.keyboard.core.media

enum class EmojiCategory(val label: String) {
    RECENT("Recent"),
    FAVORITES("Favorites"),
    SMILEYS("Smileys"),
    GESTURES("Gestures"),
    HEARTS("Hearts"),
    ANIMALS("Animals"),
    FOOD("Food"),
    OBJECTS("Objects"),
    SYMBOLS("Symbols"),
}

enum class SkinToneModifier(val label: String, val modifier: String) {
    DEFAULT("Default", ""),
    LIGHT("Light", "\uD83C\uDFFB"),
    MEDIUM_LIGHT("Medium-Light", "\uD83C\uDFFC"),
    MEDIUM("Medium", "\uD83C\uDFFD"),
    MEDIUM_DARK("Medium-Dark", "\uD83C\uDFFE"),
    DARK("Dark", "\uD83C\uDFFF"),
}

data class EmojiEntry(
    val unicode: String,
    val name: String,
    val category: EmojiCategory,
    val keywords: List<String>,
    val supportsSkinTone: Boolean = false,
) {
    /**
     * Applies a Fitzpatrick skin tone modifier cleanly when supported,
     * stripping trailing Variation Selector-16 (U+FE0F) before appending the modifier.
     */
    fun withSkinTone(tone: SkinToneModifier): String {
        if (!supportsSkinTone || tone == SkinToneModifier.DEFAULT) return unicode
        val base = unicode.removeSuffix("\uFE0F")
        return base + tone.modifier
    }
}

/**
 * Offline curated Unicode emoji catalog with categories, keyword search,
 * word-to-emoji suggestions, skin tone support, recents, and favorites.
 */
object EmojiCatalog {

    val entries: List<EmojiEntry> = listOf(
        // Smileys
        EmojiEntry("😀", "grinning face", EmojiCategory.SMILEYS, listOf("happy", "smile", "grin", "joy")),
        EmojiEntry("😁", "beaming face", EmojiCategory.SMILEYS, listOf("happy", "smile", "grin")),
        EmojiEntry("😂", "face with tears of joy", EmojiCategory.SMILEYS, listOf("laugh", "lol", "funny", "haha")),
        EmojiEntry("🤣", "rolling on the floor laughing", EmojiCategory.SMILEYS, listOf("laugh", "rofl", "funny")),
        EmojiEntry("😊", "smiling face with smiling eyes", EmojiCategory.SMILEYS, listOf("happy", "smile", "blush")),
        EmojiEntry("😍", "smiling face with heart eyes", EmojiCategory.SMILEYS, listOf("love", "heart", "crush")),
        EmojiEntry("🥰", "smiling face with hearts", EmojiCategory.SMILEYS, listOf("love", "affection", "warm")),
        EmojiEntry("😎", "smiling face with sunglasses", EmojiCategory.SMILEYS, listOf("cool", "sunglasses")),
        EmojiEntry("🤔", "thinking face", EmojiCategory.SMILEYS, listOf("think", "hmm", "wonder")),
        EmojiEntry("😢", "crying face", EmojiCategory.SMILEYS, listOf("sad", "cry", "tear")),
        EmojiEntry("😭", "loudly crying face", EmojiCategory.SMILEYS, listOf("sad", "cry", "sob")),
        EmojiEntry("😡", "enraged face", EmojiCategory.SMILEYS, listOf("angry", "mad", "rage")),
        EmojiEntry("🥳", "partying face", EmojiCategory.SMILEYS, listOf("party", "celebrate", "birthday")),
        EmojiEntry("😴", "sleeping face", EmojiCategory.SMILEYS, listOf("sleep", "tired", "zzz")),

        // Gestures (skin tone supported)
        EmojiEntry("👍", "thumbs up", EmojiCategory.GESTURES, listOf("ok", "yes", "like", "good", "thumbs"), supportsSkinTone = true),
        EmojiEntry("👎", "thumbs down", EmojiCategory.GESTURES, listOf("no", "bad", "dislike", "thumbs"), supportsSkinTone = true),
        EmojiEntry("👏", "clapping hands", EmojiCategory.GESTURES, listOf("clap", "applause", "bravo"), supportsSkinTone = true),
        EmojiEntry("🙏", "folded hands", EmojiCategory.GESTURES, listOf("thanks", "thank", "please", "pray"), supportsSkinTone = true),
        EmojiEntry("👋", "waving hand", EmojiCategory.GESTURES, listOf("hello", "hi", "bye", "wave"), supportsSkinTone = true),
        EmojiEntry("✌️", "victory hand", EmojiCategory.GESTURES, listOf("peace", "victory", "two"), supportsSkinTone = true),
        EmojiEntry("👌", "ok hand", EmojiCategory.GESTURES, listOf("ok", "perfect", "nice"), supportsSkinTone = true),
        EmojiEntry("💪", "flexed biceps", EmojiCategory.GESTURES, listOf("strong", "muscle", "gym"), supportsSkinTone = true),
        EmojiEntry("🤝", "handshake", EmojiCategory.GESTURES, listOf("deal", "agree", "handshake")),

        // Hearts
        EmojiEntry("❤️", "red heart", EmojiCategory.HEARTS, listOf("love", "heart", "red")),
        EmojiEntry("💙", "blue heart", EmojiCategory.HEARTS, listOf("love", "heart", "blue")),
        EmojiEntry("💚", "green heart", EmojiCategory.HEARTS, listOf("love", "heart", "green")),
        EmojiEntry("💛", "yellow heart", EmojiCategory.HEARTS, listOf("love", "heart", "yellow")),
        EmojiEntry("🖤", "black heart", EmojiCategory.HEARTS, listOf("heart", "black")),
        EmojiEntry("💔", "broken heart", EmojiCategory.HEARTS, listOf("sad", "broken", "heart")),
        EmojiEntry("✨", "sparkles", EmojiCategory.HEARTS, listOf("sparkle", "magic", "shine")),
        EmojiEntry("🔥", "fire", EmojiCategory.HEARTS, listOf("fire", "lit", "hot")),

        // Animals
        EmojiEntry("🐱", "cat face", EmojiCategory.ANIMALS, listOf("cat", "kitty", "pet")),
        EmojiEntry("🐶", "dog face", EmojiCategory.ANIMALS, listOf("dog", "puppy", "pet")),
        EmojiEntry("🦊", "fox", EmojiCategory.ANIMALS, listOf("fox", "animal")),
        EmojiEntry("🦁", "lion", EmojiCategory.ANIMALS, listOf("lion", "king")),
        EmojiEntry("🦋", "butterfly", EmojiCategory.ANIMALS, listOf("butterfly", "nature")),

        // Food
        EmojiEntry("☕", "hot beverage", EmojiCategory.FOOD, listOf("coffee", "tea", "morning")),
        EmojiEntry("🍕", "pizza", EmojiCategory.FOOD, listOf("pizza", "food")),
        EmojiEntry("🍔", "hamburger", EmojiCategory.FOOD, listOf("burger", "food")),
        EmojiEntry("🎂", "birthday cake", EmojiCategory.FOOD, listOf("cake", "birthday", "party")),
        EmojiEntry("🍎", "red apple", EmojiCategory.FOOD, listOf("apple", "fruit")),

        // Objects & Symbols (including ZWJ family & flag sequence)
        EmojiEntry("📱", "mobile phone", EmojiCategory.OBJECTS, listOf("phone", "mobile", "android")),
        EmojiEntry("💻", "laptop", EmojiCategory.OBJECTS, listOf("laptop", "computer", "code")),
        EmojiEntry("🎉", "party popper", EmojiCategory.OBJECTS, listOf("party", "congrats", "celebrate")),
        EmojiEntry("🚀", "rocket", EmojiCategory.OBJECTS, listOf("rocket", "launch", "fast")),
        EmojiEntry("👨‍👩‍👧‍👦", "family", EmojiCategory.OBJECTS, listOf("family", "home")),
        EmojiEntry("🇧🇩", "flag bangladesh", EmojiCategory.SYMBOLS, listOf("bangladesh", "bd", "flag")),
        EmojiEntry("✅", "check mark button", EmojiCategory.SYMBOLS, listOf("check", "done", "yes")),
        EmojiEntry("❌", "cross mark", EmojiCategory.SYMBOLS, listOf("no", "cancel", "wrong")),
        EmojiEntry("⭐", "star", EmojiCategory.SYMBOLS, listOf("star", "favorite", "rating")),
        EmojiEntry("💯", "hundred points", EmojiCategory.SYMBOLS, listOf("100", "perfect", "score")),
    )

    fun byCategory(category: EmojiCategory): List<EmojiEntry> =
        entries.filter { it.category == category }

    fun search(query: String): List<EmojiEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return entries
        return entries.filter { entry ->
            entry.name.contains(q) || entry.keywords.any { it.contains(q) }
        }
    }

    fun suggestForWord(word: String, limit: Int = 4): List<EmojiEntry> {
        val clean = word.trim().lowercase()
        if (clean.length < 2) return emptyList()
        return entries.filter { entry ->
            entry.keywords.any { it == clean }
        }.take(limit)
    }
}

class EmojiHistoryStore(
    private val maxRecent: Int = 36,
) {
    private val recent = ArrayDeque<String>()
    private val favorites = LinkedHashSet<String>()

    fun recordUsed(emoji: String) {
        if (emoji.isBlank()) return
        recent.remove(emoji)
        recent.addFirst(emoji)
        while (recent.size > maxRecent) {
            recent.removeLast()
        }
    }

    fun recentEmojis(): List<String> = recent.toList()

    fun toggleFavorite(emoji: String): Boolean {
        if (emoji.isBlank()) return false
        return if (favorites.contains(emoji)) {
            favorites.remove(emoji)
            false
        } else {
            favorites.add(emoji)
            true
        }
    }

    fun isFavorite(emoji: String): Boolean = favorites.contains(emoji)

    fun favoriteEmojis(): List<String> = favorites.toList()
}
