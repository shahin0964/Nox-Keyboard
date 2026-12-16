package com.nox.keyboard.core

import com.nox.keyboard.core.analytics.LocalTypingAnalytics
import com.nox.keyboard.core.billing.NoxFeature
import com.nox.keyboard.core.billing.SubscriptionState
import com.nox.keyboard.core.billing.SubscriptionTier
import com.nox.keyboard.core.billing.VerifiedEntitlement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsAndBillingTest {

    @Test
    fun `local typing analytics computes daily and weekly stats while excluding sensitive fields`() {
        val analytics = LocalTypingAnalytics(analyticsEnabled = true)

        // Sensitive field input must NEVER be counted
        analytics.recordKeystroke("2026-12-16", 1_000L, isSensitiveField = true)
        analytics.recordWordCommitted("2026-12-16", "en-US", 1_500L, isSensitiveField = true)
        assertEquals(0, analytics.dailySummary("2026-12-16").wordsTyped)

        // Normal typing burst across English & Bengali
        analytics.recordKeystroke("2026-12-16", 10_000L, isSensitiveField = false)
        analytics.recordKeystroke("2026-12-16", 12_000L, isSensitiveField = false)
        analytics.recordKeystroke("2026-12-16", 13_000L, isSensitiveField = false, isBackspaceOrCorrection = true)
        analytics.recordWordCommitted("2026-12-16", "en-US", 14_000L, isSensitiveField = false)
        analytics.recordWordCommitted("2026-12-16", "bn-BD", 16_000L, isSensitiveField = false)

        val day = analytics.dailySummary("2026-12-16")
        assertEquals(2, day.wordsTyped)
        assertEquals(1, day.wordsByLocale["en-US"])
        assertEquals(1, day.wordsByLocale["bn-BD"])
        assertTrue(day.estimatedWpm > 0)
        assertTrue(day.estimatedAccuracy in 0.6..0.7)

        val week = analytics.weeklySummary(listOf("2026-12-16"))
        assertEquals(2, week.totalWords)

        // Reset & disable controls
        analytics.resetAll()
        assertEquals(0, analytics.dailySummary("2026-12-16").wordsTyped)

        analytics.analyticsEnabled = false
        analytics.recordWordCommitted("2026-12-16", "en-US", 20_000L, isSensitiveField = false)
        assertEquals(0, analytics.dailySummary("2026-12-16").wordsTyped)
    }

    @Test
    fun `entitlement never trusts unverified client flags and never restricts essential typing`() {
        val now = 1_700_000_000_000L

        // Unverified client claiming NOX_PRO must fail closed for premium, while keeping essential typing free
        val unverified = VerifiedEntitlement(
            tier = SubscriptionTier.NOX_PRO,
            state = SubscriptionState.ACTIVE,
            verifiedByBackend = false,
        )
        assertFalse(unverified.isPremiumActive(now))
        assertFalse(unverified.canAccess(NoxFeature.PREMIUM_AI_ALLOWANCE, now))
        assertTrue(unverified.canAccess(NoxFeature.ESSENTIAL_TYPING, now))
        assertTrue(unverified.canAccess(NoxFeature.OFFLINE_LANGUAGES, now))

        // Backend-verified active subscription
        val active = VerifiedEntitlement(
            tier = SubscriptionTier.NOX_PRO,
            state = SubscriptionState.ACTIVE,
            verifiedByBackend = true,
            expiresAtEpochMs = now + 86_400_000L,
            verifiedAtEpochMs = now,
        )
        assertTrue(active.isPremiumActive(now))
        assertTrue(active.canAccess(NoxFeature.ADVANCED_THEMES, now))

        // Expired subscription reverts cleanly
        assertFalse(active.isPremiumActive(now + 100_000_000L))

        // Revoked/refunded subscription immediately loses premium access
        val revoked = active.copy(state = SubscriptionState.REVOKED_REFUNDED)
        assertFalse(revoked.isPremiumActive(now))
        assertTrue(revoked.canAccess(NoxFeature.ESSENTIAL_TYPING, now))
    }
}
