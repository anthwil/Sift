package com.anthwil.sift.billing

import android.app.Activity
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.anthwil.sift.data.Store
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class PlanOption(
    val basePlanId: String,
    val offerToken: String,
    val price: String,
    /** ISO-8601 period, e.g. P1M or P1Y */
    val period: String,
    val trialDays: Int,
)

/**
 * Google Play subscriptions. In Play Console create ONE subscription with id
 * "premium" and two base plans, "monthly" ($2.99) and "yearly" ($23.99), each with a
 * 3-day free-trial offer (Features.TRIAL_DAYS). Play enforces one trial per Google account.
 *
 * Note: this checks purchases on the device. That's fine for launch; add server-side
 * verification later if piracy becomes a problem.
 */
class BillingManager(context: android.content.Context, private val store: Store) : PurchasesUpdatedListener {

    companion object { const val PRODUCT_ID = "premium" }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val client = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    private var details: ProductDetails? = null
    private val _plans = MutableStateFlow<List<PlanOption>>(emptyList())
    val plans: StateFlow<List<PlanOption>> = _plans
    private val _available = MutableStateFlow(false)
    /** False when Play isn't reachable (e.g. app sideloaded, not installed from Play). */
    val available: StateFlow<Boolean> = _available

    fun connect() {
        if (client.isReady) return
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    _available.value = true
                    scope.launch { refresh(); loadPlans() }
                }
            }
            override fun onBillingServiceDisconnected() { _available.value = false }
        })
    }

    /** Re-reads active subscriptions from Play. Also serves as "Restore purchases". */
    suspend fun refresh() {
        if (!client.isReady) { connect(); return }
        val res = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        )
        if (res.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            handle(res.purchasesList, authoritative = true)
        }
    }

    private suspend fun loadPlans() {
        val params = QueryProductDetailsParams.newBuilder().setProductList(listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_ID)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        )).build()
        val res = client.queryProductDetails(params)
        val pd = res.productDetailsList?.firstOrNull() ?: return
        details = pd
        // Play only returns offers this user is eligible for, so a trial offer
        // disappears automatically once they've used it.
        _plans.value = pd.subscriptionOfferDetails.orEmpty()
            .groupBy { it.basePlanId }
            .map { (basePlan, offers) ->
                val best = offers.firstOrNull { o -> o.pricingPhases.pricingPhaseList.any { it.priceAmountMicros == 0L } }
                    ?: offers.first()
                val phases = best.pricingPhases.pricingPhaseList
                val trial = phases.firstOrNull { it.priceAmountMicros == 0L }
                val paid = phases.last()
                PlanOption(
                    basePlanId = basePlan,
                    offerToken = best.offerToken,
                    price = paid.formattedPrice,
                    period = paid.billingPeriod,
                    trialDays = trial?.billingPeriod?.let(::periodToDays) ?: 0,
                )
            }
            .sortedBy { if (it.period.endsWith("Y")) 1 else 0 }
    }

    fun launch(activity: Activity, plan: PlanOption) {
        val pd = details ?: return
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(pd)
                .setOfferToken(plan.offerToken)
                .build()
        )).build()
        client.launchBillingFlow(activity, params)
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            scope.launch { handle(purchases, authoritative = false) }
        }
    }

    private suspend fun handle(purchases: List<Purchase>, authoritative: Boolean) {
        val active = purchases.filter {
            it.purchaseState == Purchase.PurchaseState.PURCHASED && PRODUCT_ID in it.products
        }
        for (p in active) {
            if (!p.isAcknowledged) {
                // Unacknowledged purchases are refunded by Play after 3 days.
                client.acknowledgePurchase(
                    AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()
                )
            }
        }
        val isActive = active.isNotEmpty()
        if (authoritative || isActive) {
            store.update { it.copy(premiumActive = isActive) }
        }
    }
}

private fun periodToDays(iso: String): Int {
    val m = Regex("P(\\d+)([DWMY])").find(iso) ?: return 0
    val n = m.groupValues[1].toInt()
    return when (m.groupValues[2]) { "D" -> n; "W" -> n * 7; "M" -> n * 30; else -> n * 365 }
}
