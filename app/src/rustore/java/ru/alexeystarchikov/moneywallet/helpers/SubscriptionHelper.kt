package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.synchronization.domain.SyncInfo
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.RuStorePurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import ru.rustore.sdk.billingclient.RuStoreBillingClient
import ru.rustore.sdk.billingclient.RuStoreBillingClientFactory
import ru.rustore.sdk.billingclient.model.purchase.PaymentResult
import ru.rustore.sdk.billingclient.model.purchase.Purchase
import ru.rustore.sdk.billingclient.model.purchase.PurchaseState
import ru.rustore.sdk.billingclient.utils.pub.checkPurchasesAvailability
import ru.rustore.sdk.billingclient.utils.resolveForBilling
import ru.rustore.sdk.core.exception.RuStoreException
import ru.rustore.sdk.core.exception.RuStoreNotInstalledException
import ru.rustore.sdk.core.exception.RuStoreUserUnauthorizedException
import ru.rustore.sdk.core.feature.model.FeatureAvailabilityResult
import java.io.Closeable
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class SubscriptionHelper(
    private val purchaseService: PurchaseService,
    private val licenseService: LicenseService,
    private val authWrapper: AuthLayerWrapper,
    private val scope: CoroutineScope
) : Closeable {
    private var _client: RuStoreBillingClient? = null
    private var showProgressHandler: ((String) -> Unit)? = null
    private var hideProgressHandler: (() -> Unit)? = null
    private var errorHandler: (() -> Unit)? = null

    fun setShowProgressHandler(handler: ((String) -> Unit)?) {
        this.showProgressHandler = handler
    }

    fun setHideProgressHandler(handler: (() -> Unit)?) {
        this.hideProgressHandler = handler
    }

    fun setErrorHandler(handler: (() -> Unit)?) {
        this.errorHandler = handler
    }

    fun launchBilling(activity: Activity, onError: (String) -> Unit) =
        createRuStoreBilling(activity, onError)

    fun onActivityResult(requestCode: Int, data: Intent?) {}

    fun onNewIntent(intent: Intent?) = _client?.onNewIntent(intent)

    override fun close() {}

    private fun createRuStoreBilling(
        activity: Activity,
        onError: (String) -> Unit
    ) {
        doCreateClient(activity, onError)
//        RuStoreBillingClient.checkPurchasesAvailability(activity)
//            .addOnSuccessListener { result ->
//                when (result) {
//                    FeatureAvailabilityResult.Available -> {
//                        // Process purchases available
//                        doCreateClient(activity, onError)
//                    }
//
//                    is FeatureAvailabilityResult.Unavailable -> {
//                        CrashesHelper.logError(
//                            result.cause,
//                            "SubscriptionHelper.checkPurchasesAvailability.addOnSuccessListener"
//                        )
//                        onError("RuStore is not available")
//                        errorHandler?.invoke()
//                    }
//                }
//            }
//            .addOnFailureListener { throwable ->
//                CrashesHelper.logError(
//                    throwable,
//                    "SubscriptionHelper.checkPurchasesAvailability"
//                )
//                onError("Exception while checking RuStore from SubscriptionHelper")
//                errorHandler?.invoke()
//            }
    }

    private fun doCreateClient(
        activity: Activity,
        onError: (String) -> Unit
    ) {
        _client = RuStoreBillingClientFactory.create(
            context = activity,
            consoleApplicationId = "278490047",
            deeplinkScheme = "mwapp",
            externalPaymentLoggerFactory = { tag -> PaymentLogger("${tag}_SubscriptionHelper") },
            debugLogs = true,
            themeProvider = null
        )
        _client?.purchases?.getPurchases()
            ?.addOnSuccessListener { purchases: List<Purchase> ->
                val purchase = purchases
                    .filter {
                        (it.purchaseState == PurchaseState.CONFIRMED || it.purchaseState == PurchaseState.PAID)
                                && it.productId == SyncInfo.SUBSCRIPTION_ID
                    }
                    .sortedByDescending { it.purchaseTime }
                    .firstOrNull()
                val monthAgo = Calendar.getInstance(Locale.getDefault()).apply {
                    add(Calendar.MONTH, -1)
                }.time
                // CONFIRMED state is necessary for non-consumable purchases
                if ((purchase?.purchaseState == PurchaseState.CONFIRMED || purchase?.purchaseState == PurchaseState.PAID)
                    && monthAgo > purchase.purchaseTime
                ) {
                    payComplete(
                        activity,
                        purchase.purchaseId ?: "",
                        purchase.purchaseTime?.time
                            ?: Calendar.getInstance(Locale.getDefault()).timeInMillis,
                        purchase.orderId ?: "",
                        purchase.invoiceId ?: "",
                        purchase.amount?.let { it / 100.0 } ?: -1.0,
                        purchase.currency ?: "",
                        purchase.quantity ?: 0,
                        purchase.developerPayload,
                        purchase.subscriptionToken
                    )
                    _client = null
                } else {
                    launchRuStoreBilling(activity, onError)
                }
            }
            ?.addOnFailureListener { throwable: Throwable ->
                if (throwable is RuStoreNotInstalledException) {
                    onError("RuStore is not installed")
                } else if (throwable is RuStoreUserUnauthorizedException) {
                    onError("RuStore User Not Authorized")
                } else {
                    CrashesHelper.logError(
                        throwable,
                        "SubscriptionHelper.createRuStoreBilling RuStoreBillingClient.purchases.getPurchases"
                    )
                    onError("Exception while getting RuStore purchases")
                    if (throwable is RuStoreException)
                        throwable.resolveForBilling(activity)
                }
                _client = null
                errorHandler?.invoke()
            }
    }

    private fun launchRuStoreBilling(activity: Activity, onResult: (String) -> Unit) {
        _client?.purchases?.purchaseProduct(
            productId = SyncInfo.SUBSCRIPTION_ID,
            orderId = UUID.randomUUID().toString(),
            quantity = 1,
            developerPayload = "{anyAppInnerId: '123', foo: '1'}"
        )
            ?.addOnSuccessListener { paymentResult: PaymentResult ->
                when (paymentResult) {
                    is PaymentResult.Success -> {
                        _client?.products?.getProducts(listOf(SyncInfo.SUBSCRIPTION_ID))
                            ?.addOnSuccessListener { products ->
                                val product = products.firstOrNull()
                                payComplete(
                                    activity,
                                    purchaseId = paymentResult.purchaseId,
                                    purchaseTime = Date().time,
                                    orderId = paymentResult.orderId ?: "orderId",
                                    invoiceId = paymentResult.invoiceId,
                                    amount = product?.price?.let { it / 100.0 } ?: -1.0,
                                    currency = product?.currency ?: "RUB",
                                    quantity = 1,
                                    developerPayload = "{anyAppInnerId: '123'}",
                                    subscriptionToken = paymentResult.subscriptionToken
                                )
                                onResult("Payment complete")
                            }
                            ?.addOnFailureListener {
                                payComplete(
                                    activity,
                                    purchaseId = paymentResult.purchaseId,
                                    purchaseTime = Date().time,
                                    orderId = paymentResult.orderId ?: "orderId",
                                    invoiceId = paymentResult.invoiceId,
                                    amount = -1.0,
                                    currency = "RUB",
                                    quantity = 1,
                                    developerPayload = "{anyAppInnerId: '123'}",
                                    subscriptionToken = paymentResult.subscriptionToken
                                )
                                onResult("Payment complete")
                            }
                    }

                    is PaymentResult.Cancelled ->
                        // оплата завершилась без указания счета на оплату товаров или услуг
                        onResult("Purchase cancelled id=${paymentResult.purchaseId}")

                    is PaymentResult.Failure -> {
                        when (paymentResult.errorCode) {
                            40012 -> onResult("Subscription already purchased")
                            else -> onResult("Payment failure with code=${paymentResult.errorCode}")
                        }

                        val properties =
                            hashMapOf<String, String>().apply {
                                fillOSProperties(activity)
                            }
                        properties["productId"] = paymentResult.productId ?: ""
                        properties["orderId"] = paymentResult.orderId ?: ""
                        properties["purchaseId"] = paymentResult.purchaseId ?: ""
                        properties["invoiceId"] = paymentResult.invoiceId ?: ""
                        properties["errorCode"] = paymentResult.errorCode?.toString() ?: ""
                        CrashesHelper.logError(
                            Throwable(),
                            "RuStore PurchaseResult purchase error",
                            properties
                        )
                    }

                    is PaymentResult.InvalidPaymentState ->
                        // при завершении оплаты отсутствует состояние
                        onResult("Unknown payment state")
                }
                _client = null
            }
            ?.addOnFailureListener { throwable: Throwable ->
                CrashesHelper.logError(
                    throwable,
                    "SubscriptionHelper.launchRuStoreBilling RuStoreBillingClient.purchases.purchaseProduct"
                )
                onResult("Exception while purchasing subscription: ${throwable.message}")
                if (throwable is RuStoreException)
                    throwable.resolveForBilling(activity)
                _client = null
            }
    }

    private fun payComplete(
        context: Context,
        purchaseId: String,
        purchaseTime: Long,
        orderId: String,
        invoiceId: String,
        amount: Double,
        currency: String,
        quantity: Int,
        developerPayload: String?,
        subscriptionToken: String?
    ) {
        showProgressHandler?.invoke(context.getString(R.string.prefs_sync_license_finishing_rustore_purchase))

        scope.launch {
            val response = purchaseService.rustorePurchase(
                authWrapper.authHeader,
                RuStorePurchaseModel(
                    purchaseId,
                    purchaseTime,
                    orderId,
                    invoiceId,
                    amount,
                    currency,
                    quantity,
                    developerPayload,
                    false,
                    subscriptionToken
                )
            )
            delay(1000)
            hideProgressHandler?.invoke()
            if (!response.succeed)
                errorHandler?.invoke()
            licenseService.refreshLicenceStatus(context)
        }
    }
}
