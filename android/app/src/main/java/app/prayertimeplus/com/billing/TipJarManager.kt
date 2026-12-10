package app.prayertimeplus.com.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Consumable "tip the developer" purchases. Tips unlock nothing; they only say thanks.
 * Product IDs must match the one-time products set up in Google Play Console.
 */
object TipProducts {
    val ids = listOf("tip_small", "tip_medium", "tip_large")

    fun title(id: String): String = when (id) {
        "tip_small" -> "Small Tip"
        "tip_medium" -> "Medium Tip"
        "tip_large" -> "Large Tip"
        else -> "Tip"
    }
}

data class TipOption(val id: String, val title: String, val price: String, val details: ProductDetails)

data class TipJarState(
    val loading: Boolean = true,
    val unavailable: Boolean = false,
    val tips: List<TipOption> = emptyList(),
    val purchasingId: String? = null,
    val message: TipJarMessage? = null
)

enum class TipJarMessage { THANK_YOU, PENDING, FAILED }

class TipJarManager(context: Context) : PurchasesUpdatedListener {

    private val _state = MutableStateFlow(TipJarState())
    val state: StateFlow<TipJarState> = _state.asStateFlow()

    private val client: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun connect() {
        _state.update { it.copy(loading = true, unavailable = false) }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    consumeLeftoverPurchases()
                    loadProducts()
                } else {
                    _state.update { it.copy(loading = false, unavailable = true) }
                }
            }

            override fun onBillingServiceDisconnected() {
                // enableAutoServiceReconnection() reconnects on the next request.
            }
        })
    }

    fun disconnect() {
        client.endConnection()
    }

    fun purchase(activity: Activity, tip: TipOption) {
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(tip.details)
                        .build()
                )
            )
            .build()
        val result = client.launchBillingFlow(activity, params)
        if (result.responseCode == BillingClient.BillingResponseCode.OK) {
            _state.update { it.copy(purchasingId = tip.id) }
        } else {
            _state.update { it.copy(message = TipJarMessage.FAILED) }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases.orEmpty().forEach { handlePurchase(it, showThanks = true) }
                _state.update { it.copy(purchasingId = null) }
            }
            BillingClient.BillingResponseCode.USER_CANCELED ->
                _state.update { it.copy(purchasingId = null) }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                // An earlier tip was never consumed; consume it so the user can tip again.
                consumeLeftoverPurchases()
                _state.update { it.copy(purchasingId = null, message = TipJarMessage.FAILED) }
            }
            else -> _state.update { it.copy(purchasingId = null, message = TipJarMessage.FAILED) }
        }
    }

    private fun loadProducts() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                TipProducts.ids.map { id ->
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(id)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                }
            )
            .build()
        client.queryProductDetailsAsync(params) { result, productsResult ->
            val tips = productsResult.productDetailsList
                .mapNotNull { details ->
                    val offer = details.oneTimePurchaseOfferDetails ?: return@mapNotNull null
                    offer.priceAmountMicros to TipOption(
                        id = details.productId,
                        title = TipProducts.title(details.productId),
                        price = offer.formattedPrice,
                        details = details
                    )
                }
                .sortedBy { it.first }
                .map { it.second }
            val ok = result.responseCode == BillingClient.BillingResponseCode.OK && tips.isNotEmpty()
            _state.update { it.copy(loading = false, unavailable = !ok, tips = tips) }
        }
    }

    private fun consumeLeftoverPurchases() {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        client.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases.forEach { handlePurchase(it, showThanks = false) }
            }
        }
    }

    private fun handlePurchase(purchase: Purchase, showThanks: Boolean) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> {
                // Consuming acknowledges the purchase and lets the same tip be bought again.
                val params = ConsumeParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                client.consumeAsync(params) { consumeResult, _ ->
                    if (showThanks && consumeResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _state.update { it.copy(message = TipJarMessage.THANK_YOU) }
                    }
                }
            }
            Purchase.PurchaseState.PENDING ->
                if (showThanks) _state.update { it.copy(message = TipJarMessage.PENDING) }
            else -> Unit
        }
    }
}
