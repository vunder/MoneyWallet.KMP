package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.view.View
import com.android.billingclient.api.*
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.synchronization.domain.SyncInfo
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.GooglePurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import java.io.Closeable

class SubscriptionHelper(
    private val purchaseService: PurchaseService,
    private val licenseService: LicenseService,
    private val authWrapper: AuthLayerWrapper,
    private val scope: CoroutineScope
) : Closeable {
    private var googleBillingClient: BillingClient? = null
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

    fun launchBilling(activity: Activity, view: View) {
        destroyGoogleBillingClient()
        googleBillingClient = BillingClient.newBuilder(activity)
            .enablePendingPurchases()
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
                                    activity,
                                    subscriptionPurchase!!.orderId!!,
                                    subscriptionPurchase!!.isAutoRenewing,
                                    subscriptionPurchase!!.purchaseToken,
                                    subscriptionPurchase!!.signature,
                                    subscriptionPurchase!!.products.first(),
                                    subscriptionPurchase!!.purchaseTime,
                                    subscriptionPurchase!!.originalJson,
                                    subscriptionPurchase!!.purchaseState,
                                    subscriptionPurchase!!.developerPayload
                                )
                        }
                    } else
                        googlePayComplete(
                            activity,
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
            .enablePendingPurchases()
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
                            if (!subscriptionPurchase!!.isAcknowledged) {
                                val acknowledgePurchaseParams =
                                    AcknowledgePurchaseParams.newBuilder()
                                        .setPurchaseToken(subscriptionPurchase!!.purchaseToken)
                                googleBillingClient?.acknowledgePurchase(acknowledgePurchaseParams.build()) { acknowledgeBillingResult ->
                                    if (acknowledgeBillingResult.responseCode == BillingClient.BillingResponseCode.OK)
                                        googlePayComplete(
                                            activity,
                                            subscriptionPurchase!!.orderId!!,
                                            subscriptionPurchase!!.isAutoRenewing,
                                            subscriptionPurchase!!.purchaseToken,
                                            subscriptionPurchase!!.signature,
                                            subscriptionPurchase!!.products.first(),
                                            subscriptionPurchase!!.purchaseTime,
                                            subscriptionPurchase!!.originalJson,
                                            subscriptionPurchase!!.purchaseState,
                                            subscriptionPurchase!!.developerPayload
                                        )
                                }
                            } else
                                googlePayComplete(
                                    activity,
                                    subscriptionPurchase!!.orderId!!,
                                    subscriptionPurchase!!.isAutoRenewing,
                                    subscriptionPurchase!!.purchaseToken,
                                    subscriptionPurchase!!.signature,
                                    subscriptionPurchase!!.products.first(),
                                    subscriptionPurchase!!.purchaseTime,
                                    subscriptionPurchase!!.originalJson,
                                    subscriptionPurchase!!.purchaseState,
                                    subscriptionPurchase!!.developerPayload
                                )
                        else
                            querySkuDetails(activity)
                    }
                } else if (billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE) {
                    Snackbar.make(
                        view,
                        R.string.prefs_purchase_google_error,
                        Snackbar.LENGTH_LONG
                    )
                        .setAction(R.string.prefs_purchase_google_sign_in) {
                            val appPackageName: String =
                                activity.packageName // getPackageName() from Context or Activity object
                            try {
                                activity.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("market://details?id=$appPackageName")
                                    )
                                )
                            } catch (anfe: ActivityNotFoundException) {
                                activity.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://play.google.com/store/apps/details?id=$appPackageName")
                                    )
                                )
                            }
                        }
                        .show()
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
    fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {}

    private fun querySkuDetails(activity: Activity) {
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
                val billingFlowParams = BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(
                        listOf(
                            BillingFlowParams.ProductDetailsParams.newBuilder()
                                .setProductDetails(list.first { it.productId == SyncInfo.SUBSCRIPTION_ID })
                                .build()
                        )
                    )
                    .build()
                googleBillingClient?.launchBillingFlow(activity, billingFlowParams)
            } else {
                logError("Error while getting sku details " + billingResult.debugMessage)
            }
        }
    }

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
            licenseService.refreshLicenceStatus(context)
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
        Log.e(this.javaClass.simpleName, message)
    }
}
