package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.Intent
import android.view.View
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.*
import ru.rustore.sdk.billingclient.RuStoreBillingClient
import ru.rustore.sdk.billingclient.model.purchase.PaymentFinishCode
import ru.rustore.sdk.billingclient.model.purchase.PaymentResult
import ru.rustore.sdk.billingclient.model.purchase.PurchaseState
import ru.rustore.sdk.billingclient.model.purchase.response.PurchasesResponse
import ru.rustore.sdk.billingclient.utils.resolveForBilling
import ru.rustore.sdk.core.exception.RuStoreException
import ru.rustore.sdk.core.exception.RuStoreNotInstalledException
import java.util.*

class BillingHelper(
    private val activity: Activity
) {
    private var purchaseListener: ((purchased: Boolean) -> Unit)? = null

    fun setOnPurchaseListener(listener: ((purchased: Boolean) -> Unit)?): BillingHelper {
        purchaseListener = listener
        return this
    }

    fun checkPurchase() {
        CoroutineScope(Dispatchers.Default + Job()).launch(CoroutineName("RuStore.BillingHelper.checkPurchase")) {
            createRuStoreBilling(false)
        }
    }

    fun purchaseProVersion() {
        CoroutineScope(Dispatchers.Default + Job()).launch(CoroutineName("RuStore.BillingHelper.purchaseProVersion")) {
            createRuStoreBilling()
        }
    }

    fun onActivityResult(requestCode: Int, data: Intent?) {
    }

    private suspend fun createRuStoreBilling(startPurchase: Boolean = true) {
        val purchasesResponse: PurchasesResponse = try {
            RuStoreBillingClient.purchases.getPurchases(
                language = Locale.getDefault().toLanguageTag()
            )
        } catch (e: Throwable) {
            raiseListener(false)
            if (e is RuStoreNotInstalledException) {
                error("RuStore is not installed")
            } else {
                CrashesHelper.logError(
                    e,
                    "BillingHelper.createRuStoreBilling RuStoreBillingClient.purchases.getPurchases"
                )
                error("Exception while getting RuStore purchases")
                if (e is RuStoreException)
                    e.resolveForBilling(activity)
            }
            return
        }
        if (purchasesResponse.errors?.isEmpty() != true) {
            // No error
            if (purchasesResponse.purchases?.isNotEmpty() == true) {
                val purchase =
                    purchasesResponse.purchases?.firstOrNull { p -> p.productId == PreferencesHelper.PRO_VERSION }
                if (purchase?.purchaseState == PurchaseState.PAID) {
                    payComplete()
                } else if (startPurchase) {
                    launchRuStoreBilling()
                }
            } else {
                error("No purchases found in RuStore")
                raiseListener(false)
            }
        } else {
            error(
                purchasesResponse.errorMessage ?: purchasesResponse.errors?.first()?.description
                ?: ""
            )
            val properties =
                hashMapOf<String, String>().apply { fillOSProperties(activity) }
            properties["Error.code"] = purchasesResponse.code.toString()
            properties["Error.errorMessage"] = purchasesResponse.errorMessage ?: ""
            properties["Error.errorDescription"] = purchasesResponse.errorDescription ?: ""
            properties["Error.traceId"] = purchasesResponse.traceId ?: ""
            purchasesResponse.errors?.forEachIndexed { index, error ->
                properties["Err${index}.name"] = error.name ?: ""
                properties["Err${index}.code"] = error.code?.toString() ?: ""
                properties["Err${index}.description"] = error.description ?: ""
            }
            CrashesHelper.logError(
                Throwable(),
                "BillingHelper.createRuStoreBilling.RuStoreBillingClient.purchases.getPurchases",
                properties
            )
            raiseListener(false)
        }
    }

    private suspend fun launchRuStoreBilling() {
        try {
            RuStoreBillingClient.purchases.resultObserver().collect { result: PaymentResult ->
                when (result) {
                    is PaymentResult.InvoiceResult -> {
                        // оплата завершилась с результатом
//                        if (result.finishCode == PaymentFinishCode.SUCCESSFUL_PAYMENT) {
//                            payComplete()
//                        } else {
//                            val properties =
//                                hashMapOf<String, String>().apply { fillOSProperties(activity) }
//                            properties["invoiceId"] = result.invoiceId
//                            properties["finishCode"] = result.finishCode.toString()
//                            CrashesHelper.logError(
//                                Throwable(),
//                                "RuStore InvoiceResult purchase error",
//                                properties
//                            )
//                        }
                        error("Payment complete")
                    }
                    is PaymentResult.InvalidInvoice ->
                        // оплата завершилась без указания счета на оплату товаров или услуг
                        error("Invalid invoice with id=${result.invoiceId}")
                    is PaymentResult.PurchaseResult -> {
                        if (result.productId == PreferencesHelper.PRO_VERSION) {
                            //результат успешного завершения покупки цифрового товара
                            if (result.finishCode == PaymentFinishCode.SUCCESSFUL_PAYMENT) {
                                payComplete()
                            } else {
                                val properties =
                                    hashMapOf<String, String>().apply { fillOSProperties(activity) }
                                properties["productId"] = result.productId
                                properties["orderId"] = result.orderId ?: ""
                                properties["purchaseId"] = result.purchaseId
                                properties["finishCode"] = result.finishCode.toString()
                                CrashesHelper.logError(
                                    Throwable(),
                                    "RuStore PurchaseResult purchase error",
                                    properties
                                )
                            }
                        }
                    }
                    is PaymentResult.InvalidPurchase ->
                        // при оплате цифрового товара оплата завершилась с ошибкой
                        error("Invalid purchase with error code ${result.errorCode}")
                    is PaymentResult.InvalidPaymentState ->
                        // при завершении оплаты отсутствует состояние
                        error("Unknown payment state")
                }
            }
        } catch (e: Throwable) {
            CrashesHelper.logError(
                e,
                "BillingHelper.createRuStoreBilling launchRuStoreBilling RuStoreBillingClient.purchases.resultObserver"
            )
            error("Exception observing purchase state")
            raiseListener(false)
            if (e is RuStoreException)
                e.resolveForBilling(activity)
        }

        try {
            RuStoreBillingClient.purchases.purchaseProduct(
                context = activity,
                productId = PreferencesHelper.PRO_VERSION,
                orderId = UUID.randomUUID().toString(),
                quantity = 1,
                developerPayload = "{anyAppInnerId: '123'}"
            )
        } catch (e: Throwable) {
            CrashesHelper.logError(
                e,
                "BillingHelper.createRuStoreBilling launchRuStoreBilling RuStoreBillingClient.purchases.purchaseProduct"
            )
            error("Exception purchasing product")
            raiseListener(false)
            if (e is RuStoreException)
                e.resolveForBilling(activity)
        }
    }

    private fun payComplete() {
        raiseListener(true)
    }

    private fun error(message: String) {
        Snackbar.make(
            activity.findViewById<View>(android.R.id.content).rootView,
            message,
            Snackbar.LENGTH_LONG
        ).show()
        raiseListener(false)
    }

    private fun raiseListener(purchased: Boolean) {
        purchaseListener?.invoke(purchased)
    }
}
