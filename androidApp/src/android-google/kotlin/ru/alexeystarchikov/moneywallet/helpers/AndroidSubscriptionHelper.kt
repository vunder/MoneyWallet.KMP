package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.content.Intent
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.AndroidApp
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.AndroidSubscriptionHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.SyncInfo
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.GooglePurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.ServerLicenseService
import java.io.Closeable

class AndroidSubscriptionHelper(
    private val context: Context,
    private val purchaseService: ServerLicenseService,
    private val licenseService: LicenseService,
    private val authWrapper: AuthLayerWrapper,
    private val scope: CoroutineScope,
    private val crashLogger: CrashLogger
) : AndroidSubscriptionHelper, Closeable {
    private var googleBillingClient: BillingClient? = null
    private var showProgressHandler: ((String) -> Unit)? = null
    private var hideProgressHandler: (() -> Unit)? = null
    private var errorHandler: (() -> Unit)? = null

    override fun isAvailable() = true

    override fun setShowProgressHandler(handler: ((String) -> Unit)?) {
        this.showProgressHandler = handler
    }

    override fun setHideProgressHandler(handler: (() -> Unit)?) {
        this.hideProgressHandler = handler
    }

    override fun setErrorHandler(handler: (() -> Unit)?) {
        this.errorHandler = handler
    }

    override fun launchBilling(onError: (String) -> Unit) {
        destroyGoogleBillingClient()
        googleBillingClient = BillingClient.newBuilder(context)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .setListener { billingResult, purchases ->
                var subscriptionPurchase: Purchase? = null
                if ((billingResult.responseCode == BillingClient.BillingResponseCode.OK || billingResult.responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) && purchases != null) {
                    for (p in purchases) {
                        if (p.products.contains(SyncInfo.SUBSCRIPTION_ID)) {
                            subscriptionPurchase = p
                            break
                        }
                    }
                }
                if (subscriptionPurchase != null) {
                    if (!subscriptionPurchase.isAcknowledged) {
                        val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
                            .setPurchaseToken(subscriptionPurchase.purchaseToken)
                        googleBillingClient?.acknowledgePurchase(acknowledgePurchaseParams.build()) {
                            if (it.responseCode == BillingClient.BillingResponseCode.OK)
                                googlePayComplete(
                                    context,
                                    subscriptionPurchase.orderId!!,
                                    subscriptionPurchase.isAutoRenewing,
                                    subscriptionPurchase.purchaseToken,
                                    subscriptionPurchase.signature,
                                    subscriptionPurchase.products.first(),
                                    subscriptionPurchase.purchaseTime,
                                    subscriptionPurchase.originalJson,
                                    subscriptionPurchase.purchaseState,
                                    subscriptionPurchase.developerPayload
                                )
                        }
                    } else
                        googlePayComplete(
                            context,
                            subscriptionPurchase.orderId!!,
                            subscriptionPurchase.isAutoRenewing,
                            subscriptionPurchase.purchaseToken,
                            subscriptionPurchase.signature,
                            subscriptionPurchase.products.first(),
                            subscriptionPurchase.purchaseTime,
                            subscriptionPurchase.originalJson,
                            subscriptionPurchase.purchaseState,
                            subscriptionPurchase.developerPayload
                        )
                } else {
                    destroyGoogleBillingClient()
                }
            }
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .build()
        googleBillingClient?.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    var subscriptionPurchase: Purchase? = null
                    val queryParams = QueryPurchasesParams.newBuilder()
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build()
                    googleBillingClient!!.queryPurchasesAsync(queryParams) { purchasesResult, purchasesList ->
                        if (purchasesResult.responseCode == BillingClient.BillingResponseCode.OK && purchasesList.isNotEmpty()) {
                            for (p in purchasesList) {
                                if (p.products.contains(SyncInfo.SUBSCRIPTION_ID)) {
                                    subscriptionPurchase = p
                                    break
                                }
                            }
                        }
                        if (subscriptionPurchase != null)
                            if (!subscriptionPurchase.isAcknowledged) {
                                val acknowledgePurchaseParams =
                                    AcknowledgePurchaseParams.newBuilder()
                                        .setPurchaseToken(subscriptionPurchase.purchaseToken)
                                googleBillingClient?.acknowledgePurchase(acknowledgePurchaseParams.build()) { acknowledgeBillingResult ->
                                    if (acknowledgeBillingResult.responseCode == BillingClient.BillingResponseCode.OK)
                                        googlePayComplete(
                                            context,
                                            subscriptionPurchase.orderId!!,
                                            subscriptionPurchase.isAutoRenewing,
                                            subscriptionPurchase.purchaseToken,
                                            subscriptionPurchase.signature,
                                            subscriptionPurchase.products.first(),
                                            subscriptionPurchase.purchaseTime,
                                            subscriptionPurchase.originalJson,
                                            subscriptionPurchase.purchaseState,
                                            subscriptionPurchase.developerPayload
                                        )
                                }
                            } else
                                googlePayComplete(
                                    context,
                                    subscriptionPurchase.orderId!!,
                                    subscriptionPurchase.isAutoRenewing,
                                    subscriptionPurchase.purchaseToken,
                                    subscriptionPurchase.signature,
                                    subscriptionPurchase.products.first(),
                                    subscriptionPurchase.purchaseTime,
                                    subscriptionPurchase.originalJson,
                                    subscriptionPurchase.purchaseState,
                                    subscriptionPurchase.developerPayload
                                )
                        else
                            querySkuDetails()
                    }
                } else if (billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE) {
                    onError(context.getString(R.string.prefs_purchase_google_error))
                    destroyGoogleBillingClient()
                } else {
                    logError("purchase error ${billingResult.debugMessage} (code=${billingResult.responseCode})")
                }
            }

            override fun onBillingServiceDisconnected() {
                destroyGoogleBillingClient()
            }
        })
    }

    @Suppress("UNUSED_PARAMETER")
    override fun onActivityResult(requestCode: Int, data: Intent?) {
    }

    @Suppress("UNUSED_PARAMETER")
    override fun onNewIntent(intent: Intent?) {
    }

    private fun querySkuDetails() {
        val queryProductDetailsParams =
            QueryProductDetailsParams.newBuilder()
                .setProductList(
                    listOf(
                        QueryProductDetailsParams.Product.newBuilder()
                            .setProductId(SyncInfo.SUBSCRIPTION_ID)
                            .setProductType(BillingClient.ProductType.SUBS)
                            .build()
                    )
                )
                .build()
        googleBillingClient!!.queryProductDetailsAsync(queryProductDetailsParams) { billingResult, list ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val productDetails =
                    list.productDetailsList.first { it.productId == SyncInfo.SUBSCRIPTION_ID }
                val billingFlowParams = BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(
                        listOf(
                            BillingFlowParams.ProductDetailsParams.newBuilder()
                                .setProductDetails(productDetails)
                                .setOfferToken(productDetails.subscriptionOfferDetails?.firstOrNull()?.offerToken ?: "")
                                .build()
                        )
                    )
                    .build()
                val activity = (context as AndroidApp).activity!!
                googleBillingClient?.launchBillingFlow(activity, billingFlowParams)
            } else {
                logError("Error while getting sku details " + billingResult.debugMessage)
            }
        }
    }

//    private fun createGoogleBilling(
//        productId: String,
//        isSubscription: Boolean
//    ): Channel<GooglePurchaseModel?> {
//        val channel = Channel<GooglePurchaseModel?>()
//
//        destroyGoogleBillingClient()
//        googleBillingClient = BillingClient.newBuilder(context)
//            .enablePendingPurchases(
//                PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
//            )
//            .setListener { _, _ -> }
//            .build()
//        googleBillingClient?.startConnection(object : BillingClientStateListener {
//            override fun onBillingSetupFinished(billingResult: BillingResult) {
//                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
//                    var subscriptionPurchase: Purchase? = null
//                    val queryParams = QueryPurchasesParams.newBuilder()
//                        .setProductType(if (isSubscription) BillingClient.ProductType.SUBS else BillingClient.ProductType.INAPP)
//                        .build()
//                    googleBillingClient?.queryPurchasesAsync(queryParams) { purchasesResult, purchasesList ->
//                        if (purchasesResult.responseCode == BillingClient.BillingResponseCode.OK && purchasesList.isNotEmpty()) {
//                            for (p in purchasesList) {
//                                if (p.products.contains(productId)) {
//                                    subscriptionPurchase = p
//                                    break
//                                }
//                            }
//                        }
//                        if (subscriptionPurchase != null) {
//                            if (!subscriptionPurchase!!.isAcknowledged) {
//                                val acknowledgePurchaseParams =
//                                    AcknowledgePurchaseParams.newBuilder()
//                                        .setPurchaseToken(subscriptionPurchase!!.purchaseToken)
//                                googleBillingClient?.acknowledgePurchase(acknowledgePurchaseParams.build()) { acknowledgeBillingResult ->
//                                    if (acknowledgeBillingResult.responseCode == BillingClient.BillingResponseCode.OK)
//                                        scope.launch {
//                                            channel.send(subscriptionPurchase?.toGooglePurchaseModel())
//                                        }
//                                }
//                            } else
//                                scope.launch {
//                                    channel.send(subscriptionPurchase?.toGooglePurchaseModel())
//                                }
//                        } else {
//                            scope.launch {
//                                channel.send(null)
//                            }
//                        }
//                    }
//                } else if (billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE) {
//                    destroyGoogleBillingClient()
//                    scope.launch {
//                        channel.send(null)
//                    }
//                } else {
//                    scope.launch {
//                        channel.send(null)
//                    }
//                    error("purchase error ${billingResult.debugMessage} (code=${billingResult.responseCode})")
//                }
//            }
//
//            override fun onBillingServiceDisconnected() {
//                destroyGoogleBillingClient()
//                scope.launch {
//                    channel.send(null)
//                }
//            }
//        })
//
//        return channel
//    }

//    private fun error(message: String) {
//        Log.e(TAG, message)
//        GlobalBus.post(ShowSnackbarMessageEvent(message))
//    }

//    private fun Purchase.toGooglePurchaseModel() =
//        GooglePurchaseModel(
//            this.orderId!!,
//            this.isAutoRenewing,
//            this.purchaseToken,
//            this.signature,
//            this.products.first(),
//            this.purchaseTime,
//            this.originalJson,
//            this.purchaseState,
//            this.developerPayload,
//            isFree = false
//        )

    private fun googlePayComplete(
        context: Context,
        orderId: String,
        isAutoRenewal: Boolean,
        purchaseToken: String,
        signature: String,
        sku: String,
        purchaseTime: Long,
        originJson: String,
        purchaseState: Int,
        developerPayload: String
    ) {
        showProgressHandler?.invoke(context.getString(R.string.prefs_sync_license_finishing_google_purchase))
        scope.launch {
            val response = purchaseService.googlePurchase(
                authWrapper.authHeader,
                GooglePurchaseModel(
                    orderId,
                    isAutoRenewal,
                    purchaseToken,
                    signature,
                    sku,
                    purchaseTime,
                    originJson,
                    purchaseState,
                    developerPayload,
                    false
                )
            )
            delay(1000)
            hideProgressHandler?.invoke()
            if (!response.succeed)
                errorHandler?.invoke()
            licenseService.refreshLicenceStatus()
        }
    }

    private fun destroyGoogleBillingClient() {
        googleBillingClient?.endConnection()
        googleBillingClient = null
    }

    override fun close() {
        destroyGoogleBillingClient()
    }

    private fun logError(message: String) {
        Log.e(this::class.simpleName ?: "", message)
    }
}
