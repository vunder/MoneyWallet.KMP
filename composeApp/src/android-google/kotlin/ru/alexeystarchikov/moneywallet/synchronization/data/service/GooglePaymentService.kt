package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.PurchaseStore
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.Subscription
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PaymentService

class GooglePaymentService(
    private val context: Context
) : PaymentService {
    private val scope = CoroutineScope(Dispatchers.IO + Job())

    override suspend fun getExistingPurchase(): Subscription? {
        val channel = Channel<Subscription?>()

        val googleBillingClient = BillingClient.newBuilder(context)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
            )
            .setListener { _, _ -> }
            .build()
        googleBillingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    var subscriptionPurchase: Purchase? = null
                    val queryParams = QueryPurchasesParams.newBuilder()
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build()
                    googleBillingClient.queryPurchasesAsync(queryParams) { purchasesResult, purchasesList ->
                        if (purchasesResult.responseCode == BillingClient.BillingResponseCode.OK && purchasesList.isNotEmpty()) {
                            for (p in purchasesList) {
                                if (p.products.contains(ru.alexeystarchikov.moneywallet.synchronization.domain.SyncInfo.SUBSCRIPTION_ID)) {
                                    subscriptionPurchase = p
                                    break
                                }
                            }
                        }
                        if (subscriptionPurchase != null) {
                            if (!subscriptionPurchase!!.isAcknowledged) {
                                val acknowledgePurchaseParams =
                                    AcknowledgePurchaseParams.newBuilder()
                                        .setPurchaseToken(subscriptionPurchase!!.purchaseToken)
                                googleBillingClient.acknowledgePurchase(acknowledgePurchaseParams.build()) { acknowledgeBillingResult ->
                                    if (acknowledgeBillingResult.responseCode == BillingClient.BillingResponseCode.OK)
                                        scope.launch {
                                            channel.send(subscriptionPurchase?.toGooglePurchaseModel())
                                        }
                                }
                            } else
                                scope.launch {
                                    channel.send(subscriptionPurchase?.toGooglePurchaseModel())
                                }
                        } else {
                            scope.launch {
                                channel.send(null)
                            }
                        }
                    }
                } else if (billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE) {
                    googleBillingClient.endConnection()
                    scope.launch {
                        channel.send(null)
                    }
                } else {
                    scope.launch {
                        channel.send(null)
                    }
                    error("purchase error ${billingResult.debugMessage} (code=${billingResult.responseCode})")
                }
            }

            override fun onBillingServiceDisconnected() {
                googleBillingClient.endConnection()
                scope.launch {
                    channel.send(null)
                }
            }
        })

        return channel.receive()
    }

    private fun Purchase.toGooglePurchaseModel() =
        Subscription(
            store = PurchaseStore.Google,
            id = this.orderId!!,
            isAutoRenewing = this.isAutoRenewing,
            token = this.purchaseToken,
            signature = this.signature,
            sku = this.products.first(),
            purchaseTime = this.purchaseTime,
            originalJson = this.originalJson,
//            this.purchaseState,
            payload = this.developerPayload
        )
}