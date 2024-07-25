package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.Toast
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.google.android.material.snackbar.Snackbar
import ru.alexeystarchikov.moneywallet.R

class BillingHelper(
    private val activity: Activity
) : PurchasesUpdatedListener {
    private var purchaseListener: ((purchased: Boolean) -> Unit)? = null
    private var googleBillingClient: BillingClient? = null
    private val googleSkuDetailsMap: MutableMap<String, ProductDetails> = HashMap()

    var showErrorHandler: ((String) -> Unit)? = null

    fun setOnPurchaseListener(listener: ((purchased: Boolean) -> Unit)?): BillingHelper {
        purchaseListener = listener
        showErrorHandler = null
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
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (p in purchases) {
                if (p.products.contains(PreferencesHelper.PRO_VERSION)) {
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
            purchased = true
        } else {
            error("onPurchasesUpdated: ${billingResult.responseCode}")
        }
        if (purchased) {
            payComplete()
        } else {
            raiseListener(false)
            destroyGoogleBillingClient()
        }
    }

    private fun createGoogleBilling(startPurchase: Boolean = true) {
        destroyGoogleBillingClient()
        googleBillingClient = BillingClient.newBuilder(activity)
            .setListener(this)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .build()
        googleBillingClient?.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    val queryParams = QueryPurchasesParams.newBuilder()
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                    googleBillingClient!!.queryPurchasesAsync(queryParams) { purchasesResult, purchasesList ->
                        var purchased = false
                        if (purchasesResult.responseCode == BillingClient.BillingResponseCode.OK) {
                            for (p in purchasesList) {
                                if (p.products.contains(PreferencesHelper.PRO_VERSION)) {
                                    purchased = p.isAcknowledged
                                    break
                                }
                            }
                        }
                        when {
                            purchased -> {
                                payComplete()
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

    private fun payComplete() {
        raiseListener(true)
        destroyGoogleBillingClient()
    }

    private fun error(message: String) {
        showErrorHandler?.let {
            it(message)
        } ?: Snackbar.make(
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

    private fun raiseListener(purchased: Boolean) {
        purchaseListener?.invoke(purchased)
    }
}
