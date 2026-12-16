package com.nox.keyboard.core.billing

enum class SubscriptionTier(val id: String) {
    FREE_CORE("free_core"),
    NOX_PRO("nox_pro"),
}

enum class SubscriptionState {
    ACTIVE,
    CANCELLED_GRACE_PERIOD,
    EXPIRED,
    REVOKED_REFUNDED,
    UNVERIFIED,
}

enum class NoxFeature(val requiresPremium: Boolean) {
    // Essential keyboard capabilities are ALWAYS free and never artificially restricted.
    ESSENTIAL_TYPING(false),
    OFFLINE_LANGUAGES(false),
    PRIVACY_CONTROLS(false),

    // Optional premium capabilities
    ADVANCED_THEMES(true),
    EXTENDED_THEME_CUSTOMIZATION(true),
    EXTENDED_PERSONALIZATION(true),
    PREMIUM_AI_ALLOWANCE(true),
    EXTENDED_CLOUD_BACKUP(true),
    ADVANCED_LANGUAGE_RESOURCES(true),
}

/**
 * Backend-verified entitlement snapshot.
 * Client-side boolean flags are NEVER trusted for premium access.
 */
data class VerifiedEntitlement(
    val tier: SubscriptionTier = SubscriptionTier.FREE_CORE,
    val state: SubscriptionState = SubscriptionState.UNVERIFIED,
    val verifiedByBackend: Boolean = false,
    val expiresAtEpochMs: Long? = null,
    val verifiedAtEpochMs: Long = 0L,
) {
    fun isPremiumActive(nowEpochMs: Long): Boolean {
        if (!verifiedByBackend || tier != SubscriptionTier.NOX_PRO) return false
        if (state != SubscriptionState.ACTIVE && state != SubscriptionState.CANCELLED_GRACE_PERIOD) {
            return false
        }
        val exp = expiresAtEpochMs
        return exp == null || exp > nowEpochMs
    }

    fun canAccess(feature: NoxFeature, nowEpochMs: Long): Boolean {
        if (!feature.requiresPremium) return true
        return isPremiumActive(nowEpochMs)
    }
}

sealed interface BillingResultState {
    data class Verified(val entitlement: VerifiedEntitlement) : BillingResultState
    data object UserCancelled : BillingResultState
    data object BillingUnavailable : BillingResultState
    data class VerificationFailed(val reason: String) : BillingResultState
}

/**
 * Contract for Google Play Billing + backend purchase token verification.
 */
interface SubscriptionEntitlementClient {
    suspend fun verifyPurchaseToken(
        productId: String,
        purchaseToken: String,
    ): BillingResultState

    suspend fun restorePurchases(): BillingResultState
    suspend fun refreshEntitlement(): BillingResultState
}
