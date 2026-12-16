package com.nox.keyboard.security

/**
 * Validates untrusted user-imported theme JSON payloads and language pack resources
 * against size abuse, path traversal, and malformed metadata.
 */
object ResourceIntegrityValidator {

    const val MAX_THEME_JSON_BYTES: Int = 32_768
    private val forbiddenPathPatterns = listOf("..", "file://", "/data/", "/system/", "\u0000")

    fun validateThemeImportPayload(rawJson: String): Boolean {
        if (rawJson.isBlank() || rawJson.toByteArray(Charsets.UTF_8).size > MAX_THEME_JSON_BYTES) {
            return false
        }
        val lowered = rawJson.lowercase()
        if (forbiddenPathPatterns.any { lowered.contains(it) }) {
            return false
        }
        if ("<script" in lowered) {
            return false
        }
        return rawJson.trimStart().startsWith("{") && rawJson.trimEnd().endsWith("}")
    }

    fun validateBackgroundImagePath(path: String?): Boolean {
        if (path == null) return true
        if (path.isBlank() || path.length > 512) return false
        val lowered = path.lowercase()
        if (forbiddenPathPatterns.any { lowered.contains(it) }) return false
        return lowered.endsWith(".png") || lowered.endsWith(".jpg") || lowered.endsWith(".jpeg") || lowered.endsWith(".webp")
    }

    fun validateLanguagePackMetadata(
        id: String,
        localeTag: String,
        licenseSpdxId: String,
        respectsSensitiveFields: Boolean,
        rowCount: Int,
    ): Boolean {
        if (id.isBlank() || localeTag.isBlank() || licenseSpdxId.isBlank()) return false
        if (!respectsSensitiveFields) return false
        if (rowCount < 3) return false
        return true
    }
}
