package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PaymentLogger
import ru.alexeystarchikov.moneywallet.synchronization.domain.SyncInfo
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.PurchaseStore
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.Subscription
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PaymentService
import ru.rustore.sdk.billingclient.RuStoreBillingClient
import ru.rustore.sdk.billingclient.RuStoreBillingClientFactory
import ru.rustore.sdk.billingclient.model.purchase.Purchase
import ru.rustore.sdk.billingclient.model.purchase.PurchaseState
import ru.rustore.sdk.core.exception.RuStoreNotInstalledException
import ru.rustore.sdk.core.exception.RuStoreUserUnauthorizedException

class RuStorePaymentService(
    private val context: Context,
) : PaymentService {
    private var _client: RuStoreBillingClient? = null

    private val scope = CoroutineScope(Dispatchers.IO + Job())

    override suspend fun getExistingPurchase(): Subscription? {
        val channel = Channel<Subscription?>()
        _client = RuStoreBillingClientFactory.create(
            context,
            "278490047",
            "mwapp",
            externalPaymentLoggerFactory = { tag -> PaymentLogger("${tag}_LicenseServiceImpl") },
            debugLogs = true
        )
        _client?.purchases?.getPurchases()
            ?.addOnSuccessListener { purchases: List<Purchase> ->
                if (purchases.isNotEmpty()) {
                    val purchase = purchases
                        .sortedByDescending { it.purchaseTime }
                        .firstOrNull { it.productId == SyncInfo.SUBSCRIPTION_ID }
                    // CONFIRMED state is necessary for non-consumable purchases
                    val purchaseResult =
                        if (purchase?.purchaseState == PurchaseState.CONFIRMED || purchase?.purchaseState == PurchaseState.PAID)
                            purchase.toRuStorePurchaseModel()
                        else
                            null
                    scope.launch {
                        channel.send(purchaseResult)
                    }
                } else {
                    scope.launch {
                        channel.send(null)
                    }
                }
                _client = null
            }
            ?.addOnFailureListener { throwable: Throwable ->
                if (throwable is RuStoreNotInstalledException) {
                    error("RuStore is not installed")
                } else if (throwable is RuStoreUserUnauthorizedException) {
                    error("RuStore User Not Authorized")
                } else {
                    CrashesHelper.logError(
                        throwable,
                        "LicenseServiceImpl.createRuStoreBilling RuStoreBillingClient.purchases.getPurchases"
                    )
                    error("Exception while getting RuStore purchases")
                }
                CoroutineScope(Dispatchers.IO).launch {
                    channel.send(null)
                }
                _client = null
            }

        return channel.receive()
    }


    private fun error(message: String) {
        Log.e(TAG, message)
        GlobalBus.post(ShowSnackbarMessageEvent(message))
    }

    private fun Purchase.toRuStorePurchaseModel() =
        Subscription(
            store = PurchaseStore.RuStore,
            id = this.purchaseId ?: "",
            isAutoRenewing = false,
            sku = SyncInfo.SUBSCRIPTION_ID,
            purchaseTime = this.purchaseTime?.time ?: 0,
            signature = "",
//            this.orderId ?: "",
//            this.invoiceId ?: "",
//            this.amount?.let { it / 100.0 } ?: -1.0,
//            this.currency ?: "",
//            this.quantity ?: 0,
            originalJson = Json.encodeToString(this),
            payload = this.developerPayload ?: "",
            token = this.subscriptionToken ?: ""
        )

    companion object {
        private val TAG = LicenseService::class.java.simpleName
    }
}
