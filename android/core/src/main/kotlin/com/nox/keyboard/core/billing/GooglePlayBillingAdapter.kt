package com.nox.keyboard.core.billing

import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryPurchasesParams

/**
 * Real Google Play Billing Client wrapper (Patch 15).
 *
 * Strictly delegates purchase token verification to the Nox backend gateway;
 * never trusts unverified client-side purchase states.
 */
class GooglePlayBillingAdapter(
    context: Context,
    private val onPurchaseTokenReady: (productId: String, purchaseToken: String) -> Unit,
    private val onBillingError: (responseCode: Int, debugMessage: String) -> Unit,
) : PurchasesUpdatedListener {

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build(),
        )
        .build()

    fun connect(onConnected: () -> Unit) {
        if (billingClient.isReady) {
            onConnected()
            return
        }
        billingClient.startConnection(
            object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        onConnected()
                    } else {
                        onBillingError(result.responseCode, result.debugMessage)
                    }
                }

                override fun onBillingServiceDisconnected() {
                    onBillingError(
                        BillingClient.BillingResponseCode.SERVICE_DISCONNECTED,
                        "Google Play Billing disconnected.",
                    )
                }
            },
        )
    }

    fun queryActiveSubscriptionsForRestore() {
        if (!billingClient.isReady) {
            onBillingError(BillingClient.BillingResponseCode.SERVICE_DISCONNECTED, "Billing client not ready.")
            return
        }
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                onBillingError(result.responseCode, result.debugMessage)
                return@queryPurchasesAsync
            }
            purchases.forEach { purchase ->
                val productId = purchase.products.firstOrNull() ?: return@forEach
                onPurchaseTokenReady(productId, purchase.purchaseToken)
            }
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<com.android.billingclient.api.Purchase>?) {
        if (result.responseCode == BillingClient.BillingResponseCode.OK && !purchases.isNullOrEmpty()) {
            purchases.forEach { purchase ->
                val productId = purchase.products.firstOrNull() ?: return@forEach
                onPurchaseTokenReady(productId, purchase.purchaseToken)
            }
        } else {
            onBillingError(result.responseCode, result.debugMessage)
        }
    }

    fun release() {
        runCatching { billingClient.endConnection() }
    }
}
