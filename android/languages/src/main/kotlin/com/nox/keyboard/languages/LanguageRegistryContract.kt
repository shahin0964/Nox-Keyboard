package com.nox.keyboard.languages

/**
 * Architectural contract for language descriptors and layout registries.
 * Concrete language packs and dictionaries will be added in future patches.
 */
data class LanguageDescriptor(
    val localeTag: String,
    val displayName: String,
    val nativeName: String,
    val isRightToLeft: Boolean = false,
)

interface LanguageRegistry {
    fun supportedLanguages(): List<LanguageDescriptor>
    fun findByLocaleTag(localeTag: String): LanguageDescriptor?
}
