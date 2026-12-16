package com.nox.keyboard.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResourceIntegrityValidatorTest {

    @Test
    fun `validates imported theme JSON and rejects path traversal or oversized payloads`() {
        assertTrue(ResourceIntegrityValidator.validateThemeImportPayload("""{"schemaVersion":1,"name":"Clean"}"""))
        assertFalse(ResourceIntegrityValidator.validateThemeImportPayload("""{"imagePath":"../../etc/passwd"}"""))
        assertFalse(ResourceIntegrityValidator.validateThemeImportPayload("""{"imagePath":"file:///data/secret.png"}"""))
        assertFalse(ResourceIntegrityValidator.validateThemeImportPayload("x".repeat(40_000)))
    }

    @Test
    fun `validates background image paths and language pack metadata`() {
        assertTrue(ResourceIntegrityValidator.validateBackgroundImagePath(null))
        assertTrue(ResourceIntegrityValidator.validateBackgroundImagePath("wallpapers/bg_dark.webp"))
        assertFalse(ResourceIntegrityValidator.validateBackgroundImagePath("../secret.png"))
        assertFalse(ResourceIntegrityValidator.validateBackgroundImagePath("payload.apk"))

        assertTrue(
            ResourceIntegrityValidator.validateLanguagePackMetadata(
                id = "en_US",
                localeTag = "en-US",
                licenseSpdxId = "Apache-2.0",
                respectsSensitiveFields = true,
                rowCount = 3,
            ),
        )
        assertFalse(
            ResourceIntegrityValidator.validateLanguagePackMetadata(
                id = "bad",
                localeTag = "xx",
                licenseSpdxId = "",
                respectsSensitiveFields = false,
                rowCount = 2,
            ),
        )
    }
}
