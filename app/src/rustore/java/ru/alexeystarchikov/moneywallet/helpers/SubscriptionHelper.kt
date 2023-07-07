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
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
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
import java.io.Closeable
import java.util.*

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
        view: View,
        launchPurchase: Boolean = true
    ) {
        _client = RuStoreBillingClientFactory.create(
            activity,
            "278490047",
            "mwapp",
            externalPaymentLoggerFactory = { tag -> PaymentLogger("${tag}_SubscriptionHelper") },
            debugLogs = true
        )
        _client?.purchases?.getPurchases()
            ?.addOnCompleteListener(object : OnCompleteListener<PurchasesResponse> {
                override fun onSuccess(result: PurchasesResponse) {
                    if (result.errors?.isEmpty() != true) {
                        // No error
                        if (result.purchases?.isNotEmpty() == true) {
                            val purchase =
                                result.purchases?.firstOrNull { p -> p.productId == SyncInfo.SUBSCRIPTION_ID }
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
                            } else if (launchPurchase) {
                                launchRuStoreBilling(activity, view)
                            }
                        } else {
                            error(view, "No purchases found in RuStore")
                            errorHandler?.invoke()
                        }
                    } else {
                        error(
                            view,
                            result.errorMessage ?: result.errors?.first()?.description
                            ?: ""
                        )
                        val properties =
                            hashMapOf<String, String>().apply { fillOSProperties(activity) }
                        result.errors?.forEachIndexed { index, error ->
                            properties["Err${index}.name"] = error.name ?: ""
                            properties["Err${index}.code"] = error.code?.toString() ?: ""
                            properties["Err${index}.description"] = error.description ?: ""
                        }
                        CrashesHelper.logError(
                            Throwable(),
                            "SubscriptionHelper.createRuStoreBilling.RuStoreBillingClient.purchases.getPurchases",
                            properties
                        )
                        errorHandler?.invoke()
                    }
                }

                override fun onFailure(throwable: Throwable) {
                    if (throwable is RuStoreNotInstalledException) {
                        error(view, "RuStore is not installed")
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
            })
    }

    private fun launchRuStoreBilling(activity: Activity, view: View) {
        _client?.purchases?.purchaseProduct(
            productId = SyncInfo.SUBSCRIPTION_ID,
            orderId = UUID.randomUUID().toString(),
            quantity = 1,
            developerPayload = "{anyAppInnerId: '123'}"
        )
            ?.addOnCompleteListener(object : OnCompleteListener<PaymentResult> {
                override fun onSuccess(result: PaymentResult) {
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
                                    // обновляем статус покупки и лицензии
                                    createRuStoreBilling(activity, view, false)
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

                override fun onFailure(throwable: Throwable) {
                    CrashesHelper.logError(
                        throwable,
                        "SubscriptionHelper.createRuStoreBilling launchRuStoreBilling RuStoreBillingClient.purchases.resultObserver"
                    )
                    error(view, "Exception purchasing product")
                    if (throwable is RuStoreException)
                        throwable.resolveForBilling(activity)
                    errorHandler?.invoke()
                }
            })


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
        amount: Int,
        currency: String,
        quantity: Int,
        developerPayload: String?
    ) {
        showProgressHandler?.invoke(context.getString(R.string.prefs_sync_license_finishing_rustore_purchase))

        scope.launch {
            val response = purchaseService.rustorePurchase(
                authWrapper.authHeader,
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
