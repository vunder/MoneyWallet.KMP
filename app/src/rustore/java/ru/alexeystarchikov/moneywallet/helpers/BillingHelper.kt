package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.Intent
import android.view.View
import com.google.android.material.snackbar.Snackbar
import ru.rustore.sdk.billingclient.RuStoreBillingClient
import ru.rustore.sdk.billingclient.RuStoreBillingClientFactory
import ru.rustore.sdk.billingclient.model.purchase.PaymentFinishCode
import ru.rustore.sdk.billingclient.model.purchase.PaymentResult
import ru.rustore.sdk.billingclient.model.purchase.PurchaseState
import ru.rustore.sdk.billingclient.model.purchase.response.PurchasesResponse
import ru.rustore.sdk.billingclient.utils.resolveForBilling
import ru.rustore.sdk.core.exception.RuStoreException
import ru.rustore.sdk.core.exception.RuStoreNotInstalledException
import ru.rustore.sdk.core.tasks.OnCompleteListener
import java.util.*

class BillingHelper(
    private val activity: Activity
) {
    private var _client: RuStoreBillingClient? = null
    private var purchaseListener: ((purchased: Boolean) -> Unit)? = null

    fun setOnPurchaseListener(listener: ((purchased: Boolean) -> Unit)?): BillingHelper {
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
            ?.addOnCompleteListener(object : OnCompleteListener<PurchasesResponse> {
                override fun onSuccess(result: PurchasesResponse) {
                    if (result.errors?.isEmpty() != true) {
                        // No error
                        if (result.purchases?.isNotEmpty() == true) {
                            val purchase =
                                result.purchases?.firstOrNull { p -> p.productId == PreferencesHelper.PRO_VERSION }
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
                            result.errorMessage
                                ?: result.errors?.first()?.description
                                ?: ""
                        )
                        val properties =
                            hashMapOf<String, String>().apply { fillOSProperties(activity) }
                        properties["Error.code"] = result.code.toString()
                        properties["Error.errorMessage"] = result.errorMessage ?: ""
                        properties["Error.errorDescription"] =
                            result.errorDescription ?: ""
                        properties["Error.traceId"] = result.meta?.traceId ?: ""
                        result.errors?.forEachIndexed { index, error ->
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

                override fun onFailure(throwable: Throwable) {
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

            })
    }

    private fun launchRuStoreBilling() =
        _client?.purchases?.purchaseProduct(
            productId = PreferencesHelper.PRO_VERSION,
            orderId = UUID.randomUUID().toString(),
            quantity = 1,
            developerPayload = "{anyAppInnerId: '123'}"
        )
            ?.addOnCompleteListener(object : OnCompleteListener<PaymentResult> {
                override fun onSuccess(result: PaymentResult) {
                    when (result) {
                        is PaymentResult.InvoiceResult -> {
                            // оплата завершилась с результатом
                            if (result.finishCode == PaymentFinishCode.SUCCESSFUL_PAYMENT) {
                                payComplete()
                            } else {
                                val properties =
                                    hashMapOf<String, String>().apply { fillOSProperties(activity) }
                                properties["invoiceId"] = result.invoiceId
                                properties["finishCode"] = result.finishCode.toString()
                                CrashesHelper.logError(
                                    Throwable(),
                                    "RuStore InvoiceResult purchase error",
                                    properties
                                )
                                error("Payment complete: $result")
                            }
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
                                        hashMapOf<String, String>().apply {
                                            fillOSProperties(
                                                activity
                                            )
                                        }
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

                override fun onFailure(throwable: Throwable) {
                    CrashesHelper.logError(
                        throwable,
                        "BillingHelper.createRuStoreBilling launchRuStoreBilling RuStoreBillingClient.purchases.purchaseProduct"
                    )
                    error("Exception observing purchase state")
                    raiseListener(false)
                    if (throwable is RuStoreException)
                        throwable.resolveForBilling(activity)
                }
            })

    private fun payComplete() = raiseListener(true)

    private fun error(message: String) {
        Snackbar.make(
            activity.findViewById<View>(android.R.id.content).rootView,
            message,
            Snackbar.LENGTH_LONG
        ).show()
        raiseListener(false)
    }

    private fun raiseListener(purchased: Boolean) = purchaseListener?.invoke(purchased)
}
