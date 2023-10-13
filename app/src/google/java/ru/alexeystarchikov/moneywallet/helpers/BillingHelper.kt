package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.Toast
import com.android.billingclient.api.*
import com.google.android.material.snackbar.Snackbar
import ru.alexeystarchikov.moneywallet.R
import java.util.*

class BillingHelper(
    private val activity: Activity
) : PurchasesUpdatedListener {
    private var purchaseListener: ((purchased: Boolean, payload: String) -> Unit)? = null
    private var googleBillingClient: BillingClient? = null
    private val googleSkuDetailsMap: MutableMap<String, ProductDetails> = HashMap()

    fun setOnPurchaseListener(listener: ((purchased: Boolean, payload: String) -> Unit)?): BillingHelper {
        purchaseListener = listener
        return this
    }

    fun onNewIntent(intent: Intent?) {}

    fun checkPurchase() {
        createGoogleBilling(false)
    }

    fun purchaseProVersion() {
        createGoogleBilling()
    }

    @Suppress("UNUSED_PARAMETER")
    fun onActivityResult(requestCode: Int, data: Intent?) {
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: List<Purchase>?) {
        var purchased = false
        var payload = ""
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (p in purchases) {
                if (p.products.contains(PreferencesHelper.PRO_VERSION)) {
                    payload = p.originalJson
                    purchased = true
                    break
                } else {
                    Toast.makeText(
                        activity,
                        "Purchased ${p.products.joinToString(", ")} product(s)",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        } else if (billingResult.responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
            payload = purchases?.firstOrNull()?.originalJson ?: ""
            purchased = true
        } else {
            error("onPurchasesUpdated: ${billingResult.responseCode}")
        }
        if (purchased) {
            payComplete(payload)
        } else {
            raiseListener(false)
            destroyGoogleBillingClient()
        }
    }

    private fun createGoogleBilling(startPurchase: Boolean = true) {
        destroyGoogleBillingClient()
        googleBillingClient = BillingClient.newBuilder(activity)
            .setListener(this)
            .enablePendingPurchases()
            .build()
        googleBillingClient?.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    val queryParams = QueryPurchasesParams.newBuilder()
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                    googleBillingClient!!.queryPurchasesAsync(queryParams) { purchasesResult, purchasesList ->
                        var purchased = false
                        var payload = ""
                        if (purchasesResult.responseCode == BillingClient.BillingResponseCode.OK) {
                            for (p in purchasesList) {
                                if (p.products.contains(PreferencesHelper.PRO_VERSION)) {
                                    purchased = p.isAcknowledged
                                    payload = p.originalJson
                                    break
                                }
                            }
                        }
                        when {
                            purchased -> {
                                payComplete(payload)
                            }

                            startPurchase -> {
                                querySkuDetails()
                            }

                            else -> {
                                raiseListener(false)
                                destroyGoogleBillingClient()
                            }
                        }
                    }
                } else if (billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE) {
                    Snackbar.make(
                        activity.findViewById<View>(android.R.id.content).rootView,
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
                    raiseListener(false)
                    destroyGoogleBillingClient()
                    /**
                    GlobalEnvSetting.useHms()
                    purchaseProVersion()
                     **/
                } else {
                    error("purchase error ${billingResult.debugMessage} (code=${billingResult.responseCode})")
                }
            }

            override fun onBillingServiceDisconnected() {
                destroyGoogleBillingClient()
            }
        })
    }

    private fun querySkuDetails() {
//        val skuDetailsParamsBuilder = SkuDetailsParams.newBuilder()
//        val skuList: MutableList<String> = ArrayList()
//        skuList.add(PreferencesHelper.PRO_VERSION)
//        skuDetailsParamsBuilder.setSkusList(skuList).setType(BillingClient.SkuType.INAPP)

//        val productList = ArrayList<String>()
//        productList.add("product_id_example")
//        val params = QueryProductDetailsParams.newBuilder()
//            .setProductList(productList)

        val queryProductDetailsParams =
            QueryProductDetailsParams.newBuilder()
                .setProductList(
                    listOf(
                        QueryProductDetailsParams.Product.newBuilder()
                            .setProductId(PreferencesHelper.PRO_VERSION)
                            .setProductType(BillingClient.ProductType.INAPP)
                            .build()
                    )
                )
                .build()

        googleBillingClient?.queryProductDetailsAsync(queryProductDetailsParams) { billingResult, list ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                for (productDetails in list) {
                    googleSkuDetailsMap[productDetails.productId] = productDetails
                }
                launchGoogleBilling()
            } else {
                error("Error while getting sku details " + billingResult.debugMessage)
            }
        }
    }

    private fun launchGoogleBilling() {
        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(googleSkuDetailsMap[PreferencesHelper.PRO_VERSION]!!)
                        .build()
                )
            )
//            .setProductDetails(listOf(googleSkuDetailsMap[PreferencesHelper.PRO_VERSION]!!)
            .build()
        googleBillingClient?.launchBillingFlow(activity, billingFlowParams)
    }

    private fun payComplete(payload: String) {
        raiseListener(true, payload)
        destroyGoogleBillingClient()
    }

    private fun error(message: String) {
        Snackbar.make(
            activity.findViewById<View>(android.R.id.content).rootView,
            message,
            Snackbar.LENGTH_LONG
        ).show()
        raiseListener(false)
        destroyGoogleBillingClient()
    }

    private fun destroyGoogleBillingClient() {
        googleBillingClient?.endConnection()
    }

    private fun raiseListener(purchased: Boolean, payload: String = "") {
        purchaseListener?.invoke(purchased, payload)
    }
}
