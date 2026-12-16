package com.nox.keyboard.core.media

enum class KaomojiCategory(val label: String) {
    HAPPY("Happy"),
    LOVE("Love"),
    SHRUG("Shrug"),
    SAD("Sad"),
    SURPRISED("Surprised"),
}

data class KaomojiEntry(
    val text: String,
    val category: KaomojiCategory,
    val label: String,
)

/**
 * Curated offline Kaomoji library.
 */
object KaomojiCatalog {
    val entries: List<KaomojiEntry> = listOf(
        KaomojiEntry("(◕‿◕)", KaomojiCategory.HAPPY, "Cute smile"),
        KaomojiEntry("(ﾉ◕ヮ◕)ﾉ*:･ﾟ✧", KaomojiCategory.HAPPY, "Sparkle joy"),
        KaomojiEntry("(＾▽＾)", KaomojiCategory.HAPPY, "Cheerful"),
        KaomojiEntry("(づ｡◕‿‿◕｡)づ", KaomojiCategory.LOVE, "Hug"),
        KaomojiEntry("(♥ω♥*)", KaomojiCategory.LOVE, "Heart eyes"),
        KaomojiEntry("(っ˘з(˘⌣˘ )", KaomojiCategory.LOVE, "Affection"),
        KaomojiEntry("¯\\_(ツ)_/¯", KaomojiCategory.SHRUG, "Shrug"),
        KaomojiEntry("(¬_¬)", KaomojiCategory.SHRUG, "Unimpressed"),
        KaomojiEntry("(ಥ﹏ಥ)", KaomojiCategory.SAD, "Crying"),
        KaomojiEntry("(╥_╥)", KaomojiCategory.SAD, "Tears"),
        KaomojiEntry("(⊙_⊙)", KaomojiCategory.SURPRISED, "Shocked"),
        KaomojiEntry("(╯°□°）╯︵ ┻━┻", KaomojiCategory.SURPRISED, "Table flip"),
    )

    fun byCategory(category: KaomojiCategory): List<KaomojiEntry> =
        entries.filter { it.category == category }
}
