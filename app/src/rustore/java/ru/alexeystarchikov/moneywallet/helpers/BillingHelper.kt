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
import ru.rustore.sdk.billingclient.utils.pub.checkPurchasesAvailability
import ru.rustore.sdk.billingclient.utils.resolveForBilling
import ru.rustore.sdk.core.exception.RuStoreException
import ru.rustore.sdk.core.exception.RuStoreNotInstalledException
import ru.rustore.sdk.core.exception.RuStoreUserUnauthorizedException
import ru.rustore.sdk.core.feature.model.FeatureAvailabilityResult
import java.util.UUID

class BillingHelper(
    private val activity: Activity
) {
    private var _client: RuStoreBillingClient? = null
    private var purchaseListener: ((purchased: Boolean) -> Unit)? = null

    var showErrorHandler: ((String) -> Unit)? = null

    fun setOnPurchaseListener(listener: ((purchased: Boolean) -> Unit)?): BillingHelper {
        purchaseListener = listener
        showErrorHandler = null
        return this
    }

    fun checkPurchase() = createRuStoreBilling(false)

    fun purchaseProVersion() = createRuStoreBilling()

    fun onActivityResult(requestCode: Int, data: Intent?) {}

    fun onNewIntent(intent: Intent?) = _client?.onNewIntent(intent)

    private fun createRuStoreBilling(startPurchase: Boolean = true) {
        doCreateClient(startPurchase)
//        RuStoreBillingClient.checkPurchasesAvailability(activity)
//            .addOnSuccessListener { result ->
//                when (result) {
//                    FeatureAvailabilityResult.Available -> {
//                        // Process purchases available
//                        doCreateClient(startPurchase)
//                    }
//
//                    is FeatureAvailabilityResult.Unavailable -> {
//                        CrashesHelper.logError(
//                            result.cause,
//                            "BillingHelper.checkPurchasesAvailability.addOnSuccessListener"
//                        )
//                        error("RuStore is not available")
//                        raiseListener(false)
//                    }
//                }
//            }
//            .addOnFailureListener { throwable ->
//                CrashesHelper.logError(
//                    throwable,
//                    "BillingHelper.checkPurchasesAvailability"
//                )
//                error("Exception while checking RuStore from BillingHelper")
//                raiseListener(false)
//            }
    }

    private fun doCreateClient(startPurchase: Boolean) {
        _client = RuStoreBillingClientFactory.create(
            context = activity,
            consoleApplicationId = "278490047",
            deeplinkScheme = "mwapp",
            externalPaymentLoggerFactory = { tag -> PaymentLogger("${tag}_BillingHelper") },
            debugLogs = true
        )
        _client?.purchases?.getPurchases()
            ?.addOnSuccessListener { purchases: List<Purchase> ->
                val purchase =
                    purchases.firstOrNull { p -> p.productId == PreferencesHelper.PRO_VERSION }
                // CONFIRMED state is necessary for non-consumable purchases
                if (purchase?.purchaseState == PurchaseState.CONFIRMED || purchase?.purchaseState == PurchaseState.PAID) {
                    payComplete()
                } else if (startPurchase) {
                    launchRuStoreBilling()
                } else {
                    raiseListener(false)
                    _client = null
                }
            }
            ?.addOnFailureListener { throwable: Throwable ->
                raiseListener(false)
                if (throwable is RuStoreNotInstalledException) {
                    error("RuStore is not installed")
                } else if (throwable is RuStoreUserUnauthorizedException) {
                    error("RuStore User Not Authorized")
                } else {
                    CrashesHelper.logError(
                        throwable,
                        "BillingHelper.createRuStoreBilling RuStoreBillingClient.purchases.getPurchases"
                    )
                    error("Exception while getting RuStore purchases")
                    if (throwable is RuStoreException)
                        throwable.resolveForBilling(activity)
                }
                _client = null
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
                        payComplete()

                    is PaymentResult.Cancelled ->
                        // оплата завершилась без указания счета на оплату товаров или услуг
                        error("Purchase cancelled id=${paymentResult.purchaseId}")

                    is PaymentResult.Failure -> {
                        if (paymentResult.errorCode == 40011)
                        // Продукт уже приобретен
                            payComplete()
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
                _client = null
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
                _client = null
            }

    private fun payComplete() = raiseListener(true)

    private fun error(message: String) {
        showErrorHandler?.let {
            it(message)
        } ?: run {
            Snackbar.make(
                activity.findViewById<View>(android.R.id.content).rootView,
                message,
                Snackbar.LENGTH_LONG
            ).show()
        }
        raiseListener(false)
    }

    private fun raiseListener(purchased: Boolean) =
        purchaseListener?.invoke(purchased)
}
