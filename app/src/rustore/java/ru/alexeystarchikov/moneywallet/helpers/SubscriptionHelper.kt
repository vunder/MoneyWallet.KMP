package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.view.View
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.*
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.synchronization.domain.SyncInfo
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.RuStorePurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import ru.rustore.sdk.billingclient.RuStoreBillingClient
import ru.rustore.sdk.billingclient.model.purchase.PaymentFinishCode
import ru.rustore.sdk.billingclient.model.purchase.PaymentResult
import ru.rustore.sdk.billingclient.model.purchase.PurchaseState
import ru.rustore.sdk.billingclient.model.purchase.response.PurchasesResponse
import ru.rustore.sdk.billingclient.utils.resolveForBilling
import ru.rustore.sdk.core.exception.RuStoreException
import ru.rustore.sdk.core.exception.RuStoreNotInstalledException
import java.io.Closeable
import java.util.*

class SubscriptionHelper(
    private val purchaseService: PurchaseService,
    private val licenseService: LicenseService,
    private val msalWrapper: MSALWrapper,
    private val scope: CoroutineScope
) : Closeable {
    //    private var rustoreBillingClient: BillingClient? = null
    private var showProgressHandler: ((String) -> Unit)? = null
    private var hideProgressHandler: (() -> Unit)? = null
    private var errorHandler: (() -> Unit)? = null
    private var job: Job? = null

    fun setShowProgressHandler(handler: ((String) -> Unit)?) {
        this.showProgressHandler = handler
    }

    fun setHideProgressHandler(handler: (() -> Unit)?) {
        this.hideProgressHandler = handler
    }

    fun setErrorHandler(handler: (() -> Unit)?) {
        this.errorHandler = handler
    }

    fun launchBilling(activity: Activity, view: View) {
        job?.cancel()
        job = Job()
        CoroutineScope(Dispatchers.Default + job!!).launch(CoroutineName("RuStore.SubscriptionHelper.launchBilling")) {
            createRuStoreBilling(activity, view)
        }
    }

    fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    }

    override fun close() {
        job?.cancel()
        job = null
    }

    private suspend fun createRuStoreBilling(activity: Activity, view: View) {
        val purchasesResponse: PurchasesResponse = try {
            RuStoreBillingClient.purchases.getPurchases(
                language = Locale.getDefault().toLanguageTag()
            )
        } catch (e: Throwable) {
            if (e is RuStoreNotInstalledException) {
                error(view, "RuStore is not installed")
            } else {
                CrashesHelper.logError(
                    e,
                    "BillingHelper.createRuStoreBilling RuStoreBillingClient.purchases.getPurchases"
                )
                error(view, "Exception while getting RuStore purchases")
                if (e is RuStoreException)
                    e.resolveForBilling(activity)
            }
            errorHandler?.invoke()
            return
        }
        if (purchasesResponse.errors?.isEmpty() != true) {
            // No error
            if (purchasesResponse.purchases?.isNotEmpty() == true) {
                val purchase =
                    purchasesResponse.purchases?.firstOrNull { p -> p.productId == SyncInfo.SUBSCRIPTION_ID }
                if (purchase?.purchaseState == PurchaseState.PAID) {
                    payComplete(
                        activity,
                        purchase.purchaseId ?: "",
                        purchase.purchaseTime?.time
                            ?: Calendar.getInstance(Locale.getDefault()).timeInMillis,
                        purchase.orderId ?: "",
                        purchase.amount ?: 0,
                        purchase.currency ?: "",
                        purchase.quantity ?: 0,
                        purchase.developerPayload
                    )
                } else {
                    launchRuStoreBilling(activity, view)
                }
            } else {
                error(view, "No purchases found in RuStore")
                errorHandler?.invoke()
            }
        } else {
            error(
                view,
                purchasesResponse.errorMessage ?: purchasesResponse.errors?.first()?.description
                ?: ""
            )
            val properties =
                hashMapOf<String, String>().apply { fillOSProperties(activity) }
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
            errorHandler?.invoke()
        }
    }

    private suspend fun launchRuStoreBilling(activity: Activity, view: View) {
        try {
            RuStoreBillingClient.purchases.resultObserver().collect { result: PaymentResult ->
                when (result) {
                    is PaymentResult.InvoiceResult -> {
                        // оплата завершилась с результатом
                        error(view, "Payment complete")
//                        if (result.finishCode == PaymentFinishCode.SUCCESSFUL_PAYMENT) {
//                            payComplete(activity)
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
                    }
                    is PaymentResult.InvalidInvoice ->
                        // оплата завершилась без указания счета на оплату товаров или услуг
                        error(view, "Invalid invoice with id=${result.invoiceId}")
                    is PaymentResult.PurchaseResult -> {
                        //результат успешного завершения покупки цифрового товара
                        if (result.productId == SyncInfo.SUBSCRIPTION_ID) {
                            if (result.finishCode == PaymentFinishCode.SUCCESSFUL_PAYMENT) {

                                val purchasesResponse: PurchasesResponse = try {
                                    RuStoreBillingClient.purchases.getPurchases(
                                        language = Locale.getDefault().toLanguageTag()
                                    )
                                } catch (e: Throwable) {
                                    errorHandler?.invoke()
                                    if (e is RuStoreNotInstalledException) {
                                        error("RuStore is not installed")
                                    } else {
                                        CrashesHelper.logError(
                                            e,
                                            "SubscriptionHelper.launchRuStoreBilling RuStoreBillingClient.purchases.getPurchases"
                                        )
                                        error(view, "Exception while getting RuStore purchases")
                                        if (e is RuStoreException)
                                            e.resolveForBilling(activity)
                                    }
                                    return@collect
                                }

                                if (purchasesResponse.errors?.isEmpty() != true) {
                                    // No error
                                    if (purchasesResponse.purchases?.isNotEmpty() == true) {
                                        val purchase =
                                            purchasesResponse.purchases?.firstOrNull { p -> p.productId == SyncInfo.SUBSCRIPTION_ID }
                                        if (purchase?.purchaseState == PurchaseState.PAID) {
                                            payComplete(
                                                activity,
                                                purchase.purchaseId ?: "",
                                                purchase.purchaseTime?.time
                                                    ?: Calendar.getInstance(Locale.getDefault()).timeInMillis,
                                                purchase.orderId ?: "",
                                                purchase.amount ?: 0,
                                                purchase.currency ?: "",
                                                purchase.quantity ?: 0,
                                                purchase.developerPayload
                                            )
                                        } else {
                                            error(view, "Cannot find subscription purchase")
                                            errorHandler?.invoke()
                                        }
                                    } else {
                                        error(view, "No purchases found in RuStore")
                                        errorHandler?.invoke()
                                    }
                                } else {
                                    error(
                                        view,
                                        purchasesResponse.errorMessage
                                            ?: purchasesResponse.errors?.first()?.description
                                            ?: ""
                                    )
                                    val properties =
                                        hashMapOf<String, String>().apply {
                                            fillOSProperties(
                                                activity
                                            )
                                        }
                                    properties["Error.code"] = purchasesResponse.code.toString()
                                    properties["Error.errorMessage"] =
                                        purchasesResponse.errorMessage ?: ""
                                    properties["Error.errorDescription"] =
                                        purchasesResponse.errorDescription ?: ""
                                    properties["Error.traceId"] = purchasesResponse.traceId ?: ""
                                    purchasesResponse.errors?.forEachIndexed { index, error ->
                                        properties["Err${index}.name"] = error.name ?: ""
                                        properties["Err${index}.code"] =
                                            error.code?.toString() ?: ""
                                        properties["Err${index}.description"] =
                                            error.description ?: ""
                                    }
                                    CrashesHelper.logError(
                                        Throwable(),
                                        "SubscriptionHelper.launchRuStoreBilling.RuStoreBillingClient.purchases.getPurchases",
                                        properties
                                    )
                                    errorHandler?.invoke()
                                }
                            } else {
                                val properties =
                                    hashMapOf<String, String>().apply { fillOSProperties(activity) }
                                properties["productId"] = result.productId
                                properties["orderId"] = result.orderId ?: ""
                                properties["purchaseId"] = result.purchaseId
                                properties["finishCode"] = result.finishCode.toString()
                                CrashesHelper.logError(
                                    Throwable(),
                                    "SubscriptionHelper.launchRuStoreBilling PurchaseResult purchase error",
                                    properties
                                )
                            }
                        }
                    }
                    is PaymentResult.InvalidPurchase ->
                        // при оплате цифрового товара оплата завершилась с ошибкой
                        error(view, "Invalid purchase with error code ${result.errorCode}")
                    is PaymentResult.InvalidPaymentState ->
                        // при завершении оплаты отсутствует состояние
                        error(view, "Unknown payment state")
                }
            }
        } catch (e: Throwable) {
            CrashesHelper.logError(
                e,
                "BillingHelper.createRuStoreBilling launchRuStoreBilling RuStoreBillingClient.purchases.resultObserver"
            )
            error(view, "Exception observing purchase state")
            if (e is RuStoreException)
                e.resolveForBilling(activity)
            errorHandler?.invoke()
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
            error(view, "Exception purchasing product")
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
        amount: Int,
        currency: String,
        quantity: Int,
        developerPayload: String?
    ) {
        showProgressHandler?.invoke(context.getString(R.string.prefs_sync_license_finishing_rustore_purchase))

        scope.launch {
            val response = purchaseService.rustorePurchase(
                msalWrapper.authHeader,
                RuStorePurchaseModel(
                    purchaseId,
                    purchaseTime,
                    orderId,
                    amount,
                    currency,
                    quantity,
                    developerPayload,
                    false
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
