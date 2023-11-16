package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.view.View
import com.google.android.material.snackbar.Snackbar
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
import ru.rustore.sdk.billingclient.utils.resolveForBilling
import ru.rustore.sdk.core.exception.RuStoreException
import ru.rustore.sdk.core.exception.RuStoreNotInstalledException
import ru.rustore.sdk.core.exception.RuStoreUserUnauthorizedException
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

    fun launchBilling(activity: Activity, view: View) =
        createRuStoreBilling(activity, view)

    fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {}

    fun onNewIntent(intent: Intent?) = _client?.onNewIntent(intent)

    override fun close() {}

    private fun createRuStoreBilling(
        activity: Activity,
        view: View
    ) {
        _client = RuStoreBillingClientFactory.create(
            activity,
            "278490047",
            "mwapp",
            externalPaymentLoggerFactory = { tag -> PaymentLogger("${tag}_SubscriptionHelper") },
            debugLogs = true
        )
        _client?.purchases?.getPurchases()
            ?.addOnSuccessListener { purchases: List<Purchase> ->
                val purchase = purchases
                    .filter { it.productId == SyncInfo.SUBSCRIPTION_ID }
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
                } else {
                    launchRuStoreBilling(activity, view)
                }
            }
            ?.addOnFailureListener { throwable: Throwable ->
                if (throwable is RuStoreNotInstalledException) {
                    error(view, "RuStore is not installed")
                } else if (throwable is RuStoreUserUnauthorizedException) {
                    error("RuStore User Not Authorized")
                } else {
                    CrashesHelper.logError(
                        throwable,
                        "SubscriptionHelper.createRuStoreBilling RuStoreBillingClient.purchases.getPurchases"
                    )
                    error(view, "Exception while getting RuStore purchases")
                    if (throwable is RuStoreException)
                        throwable.resolveForBilling(activity)
                }
                errorHandler?.invoke()
            }
    }

    private fun launchRuStoreBilling(activity: Activity, view: View) {
        _client?.purchases?.purchaseProduct(
            productId = SyncInfo.SUBSCRIPTION_ID,
            orderId = UUID.randomUUID().toString(),
            quantity = 1,
            developerPayload = "{anyAppInnerId: '123'}"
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
                                error(view, "Payment complete")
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
                                error(view, "Payment complete")
                            }
                    }

                    is PaymentResult.Cancelled ->
                        // оплата завершилась без указания счета на оплату товаров или услуг
                        error(view, "Purchase cancelled id=${paymentResult.purchaseId}")

                    is PaymentResult.Failure -> {
                        error(view, "Payment failure with code=${paymentResult.errorCode}")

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
                        error(view, "Unknown payment state")
                }
            }

        try {
            _client?.purchases?.purchaseProduct(
                productId = PreferencesHelper.PRO_VERSION,
                orderId = UUID.randomUUID().toString(),
                quantity = 1,
                developerPayload = "{anyAppInnerId: '123'}"
            )
        } catch (e: Throwable) {
            CrashesHelper.logError(
                e,
                "SubscriptionHelper.createRuStoreBilling launchRuStoreBilling RuStoreBillingClient.purchases.purchaseProduct"
            )
            if (e is RuStoreException)
                e.resolveForBilling(activity)
            errorHandler?.invoke()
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

    private fun error(view: View, message: String) =
        Snackbar.make(
            view,
            message,
            Snackbar.LENGTH_LONG
        ).show()
}
