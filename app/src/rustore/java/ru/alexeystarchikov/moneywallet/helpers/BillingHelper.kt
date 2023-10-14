package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.Intent
import android.view.View
import com.google.android.material.snackbar.Snackbar
import ru.rustore.sdk.billingclient.RuStoreBillingClient
import ru.rustore.sdk.billingclient.RuStoreBillingClientFactory
import ru.rustore.sdk.billingclient.model.purchase.PaymentResult
import ru.rustore.sdk.billingclient.model.purchase.Purchase
import ru.rustore.sdk.billingclient.model.purchase.PurchaseState
import ru.rustore.sdk.billingclient.utils.resolveForBilling
import ru.rustore.sdk.core.exception.RuStoreException
import ru.rustore.sdk.core.exception.RuStoreNotInstalledException
import java.util.UUID

class BillingHelper(
    private val activity: Activity
) {
    private var _client: RuStoreBillingClient? = null
    private var purchaseListener: ((purchased: Boolean, payload: String) -> Unit)? = null

    fun setOnPurchaseListener(listener: ((purchased: Boolean, payload: String) -> Unit)?): BillingHelper {
        purchaseListener = listener
        return this
    }

    fun checkPurchase() = createRuStoreBilling(false)

    fun purchaseProVersion() = createRuStoreBilling()

    fun onActivityResult(requestCode: Int, data: Intent?) {}

    fun onNewIntent(intent: Intent?) = _client?.onNewIntent(intent)

    private fun createRuStoreBilling(startPurchase: Boolean = true) {
        _client = RuStoreBillingClientFactory.create(
            activity,
            "278490047",
            "mwapp",
            externalPaymentLoggerFactory = { tag -> PaymentLogger("${tag}_BillingHelper") },
            debugLogs = true
        )
        _client?.purchases?.getPurchases()
            ?.addOnSuccessListener { purchases: List<Purchase> ->
                val purchase =
                    purchases.firstOrNull { p -> p.productId == PreferencesHelper.PRO_VERSION }
                // CONFIRMED state is necessary for non-consumable purchases
                if (purchase?.purchaseState == PurchaseState.CONFIRMED || purchase?.purchaseState == PurchaseState.PAID) {
                    payComplete(buildString {
                        append("orderId=").appendLine(purchase.orderId)
                        append("invoiceId=").appendLine(purchase.invoiceId)
                        append("productId=").appendLine(purchase.productId)
                        append("purchaseId=").appendLine(purchase.purchaseId)
                        append("quantity=").appendLine(purchase.quantity)
                        append("developerPayload=").appendLine(purchase.developerPayload)
                        append("purchaseState=").appendLine(purchase.purchaseState?.name)
                        append("subscriptionToken=").appendLine(purchase.subscriptionToken)
                    })
                } else if (startPurchase) {
                    launchRuStoreBilling()
                } else {
                    raiseListener(false)
                }
            }
            ?.addOnFailureListener { throwable: Throwable ->
                raiseListener(false)
                if (throwable is RuStoreNotInstalledException) {
                    error("RuStore is not installed")
                } else {
                    CrashesHelper.logError(
                        throwable,
                        "BillingHelper.createRuStoreBilling RuStoreBillingClient.purchases.getPurchases"
                    )
                    error("Exception while getting RuStore purchases")
                    if (throwable is RuStoreException)
                        throwable.resolveForBilling(activity)
                }
            }
    }

    private fun launchRuStoreBilling() =
        _client?.purchases?.purchaseProduct(
            productId = PreferencesHelper.PRO_VERSION,
            orderId = UUID.randomUUID().toString(),
            quantity = 1,
            developerPayload = "{anyAppInnerId: '123'}"
        )
            ?.addOnSuccessListener { paymentResult: PaymentResult ->
                when (paymentResult) {
                    is PaymentResult.Success ->
                        // оплата завершилась с результатом
                        payComplete(buildString {
                            append("orderId=").appendLine(paymentResult.orderId)
                            append("invoiceId=").appendLine(paymentResult.invoiceId)
                            append("productId=").appendLine(paymentResult.productId)
                            append("purchaseId=").appendLine(paymentResult.purchaseId)
                            append("subscriptionToken=").appendLine(paymentResult.subscriptionToken)
                        })

                    is PaymentResult.Cancelled ->
                        // оплата завершилась без указания счета на оплату товаров или услуг
                        error("Purchase cancelled id=${paymentResult.purchaseId}")

                    is PaymentResult.Failure -> {
                        if (paymentResult.errorCode == 40011)
                        // Продукт уже приобретен
                            payComplete(buildString {
                                append("orderId=").appendLine(paymentResult.orderId)
                                append("invoiceId=").appendLine(paymentResult.invoiceId)
                                append("productId=").appendLine(paymentResult.productId)
                                append("purchaseId=").appendLine(paymentResult.purchaseId)
                                append("quantity=").appendLine(paymentResult.quantity)
                                append("errorCode=").appendLine(paymentResult.errorCode)
                            })
                        else {
                            error("Payment failure with code=${paymentResult.errorCode}")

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
                    }

                    is PaymentResult.InvalidPaymentState ->
                        // при завершении оплаты отсутствует состояние
                        error("Unknown payment state")
                }
            }
            ?.addOnFailureListener { throwable: Throwable ->
                CrashesHelper.logError(
                    throwable,
                    "BillingHelper.createRuStoreBilling launchRuStoreBilling RuStoreBillingClient.purchases.purchaseProduct"
                )
                error("Exception observing purchase state: ${throwable.message}")
                raiseListener(false)
                if (throwable is RuStoreException)
                    throwable.resolveForBilling(activity)
            }

    private fun payComplete(payload: String) = raiseListener(true, payload)

    private fun error(message: String) {
        Snackbar.make(
            activity.findViewById<View>(android.R.id.content).rootView,
            message,
            Snackbar.LENGTH_LONG
        ).show()
        raiseListener(false)
    }

    private fun raiseListener(purchased: Boolean, payload: String = "") =
        purchaseListener?.invoke(purchased, payload)
}
