package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.Intent
import android.content.IntentSender
import android.widget.Toast
import androidx.preference.PreferenceManager
import com.android.billingclient.api.*
import com.huawei.hms.iap.Iap
import com.huawei.hms.iap.entity.*
import java.util.*

class BillingHelper(private val activity: Activity) : PurchasesUpdatedListener {
    private val skuDetailsMap: MutableMap<String, SkuDetails> = HashMap()
    private var purchaseListener: OnPurchaseListener? = null
    private var billingClient: BillingClient? = null

    interface OnPurchaseListener {
        fun onPurchase(purchased: Boolean)
    }

    fun setOnPurchaseListener(listener: OnPurchaseListener?): BillingHelper {
        purchaseListener = listener
        return this
    }

    fun purchaseProVersion() {
        /**
        if (GlobalEnvSetting.isHms()) {
            Iap.getIapClient(activity).isEnvReady
                    .addOnSuccessListener {
                        val req = OwnedPurchasesReq().apply {
                            priceType = 1
                        }
                        Iap.getIapClient(activity).obtainOwnedPurchases(req)
                                .addOnSuccessListener { pr: OwnedPurchasesResult ->
                                    var purchased = false
                                    if (pr.status.isSuccess && pr.itemList.contains(PreferencesHelper.PRO_VERSION_HMS)) {
                                        val index = pr.itemList.indexOf(PreferencesHelper.PRO_VERSION_HMS)
                                        val iapData = InAppPurchaseData(pr.inAppPurchaseDataList[index])
                                        purchased = iapData.purchaseState == InAppPurchaseData.PurchaseState.PURCHASED
                                    }
                                    if (purchased) {
                                        payComplete()
                                    } else {
                                        launchBilling()
                                    }
                                }
                                .addOnFailureListener {
                                    error("Error getting current purchases")
                                    CrashesHelper.logError(it, "BillingHelper.getIapClient.obtainOwnedPurchases")
                                }
                    }
                    .addOnFailureListener { e ->
                        error("Cannot access AppGallery")
                        CrashesHelper.logError(e, "BillingHelper.getIapClient.isEnvReady")
                    }

        } else {
            createBillingClient()
        }
        **/
    }

    fun onActivityResult(requestCode: Int, data: Intent?) {
        if (requestCode == 6666) {
            if (data == null) {
                raiseListener(false)
                return
            }
            val purchaseResultInfo = Iap.getIapClient(activity).parsePurchaseResultInfoFromIntent(data)
            when (purchaseResultInfo.returnCode) {
//                OrderStatusCode.ORDER_STATE_CANCEL -> {
//                }
//                OrderStatusCode.ORDER_STATE_FAILED -> {
//                }
                OrderStatusCode.ORDER_PRODUCT_OWNED -> payComplete()
                OrderStatusCode.ORDER_STATE_SUCCESS -> {
                    // pay success.
                    payComplete()
//                    val inAppPurchaseData = purchaseResultInfo.inAppPurchaseData
//                    val inAppPurchaseDataSignature = purchaseResultInfo.inAppDataSignature
                }
                else -> raiseListener(false)
            }
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: List<Purchase>?) {
        var purchased = false
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (p in purchases) {
                val sku = p.sku
                if (sku == PreferencesHelper.PRO_VERSION) {
                    purchased = true
                    break
                } else {
                    Toast.makeText(activity, "Purchased $sku product", Toast.LENGTH_LONG).show()
                }
            }
        } else if (billingResult.responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
            purchased = true
        }
        if (purchased) {
            payComplete()
        } else {
            raiseListener(false)
            destroyBillingClient()
        }
    }

    private fun createBillingClient() {
        destroyBillingClient()
        billingClient = BillingClient.newBuilder(activity)
                .setListener(this)
                .enablePendingPurchases()
                .build()
        billingClient?.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    var purchased = false
                    val purchasesResult = billingClient!!.queryPurchases(BillingClient.SkuType.INAPP)
                    if (purchasesResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        val purchases = purchasesResult.purchasesList
                        for (p in purchases!!) {
                            val sku = p.sku
                            if (sku == PreferencesHelper.PRO_VERSION) {
                                purchased = p.isAcknowledged
                                break
                            }
                        }
                    }
                    if (purchased) {
                        payComplete()
                    } else {
                        querySkuDetails()
                    }
                } else if (billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE) {
                    /**
                    GlobalEnvSetting.useHms()
                    **/
                    destroyBillingClient()
                    purchaseProVersion()
                } else {
                    error("purchase error " + billingResult.debugMessage)
                }
            }

            override fun onBillingServiceDisconnected() {
                Toast.makeText(activity, "billing disconnected", Toast.LENGTH_SHORT).show()
                destroyBillingClient()
            }
        })
    }

    private fun querySkuDetails() {
        val skuDetailsParamsBuilder = SkuDetailsParams.newBuilder()
        val skuList: MutableList<String> = ArrayList()
        skuList.add(PreferencesHelper.PRO_VERSION)
        skuDetailsParamsBuilder.setSkusList(skuList).setType(BillingClient.SkuType.INAPP)
        billingClient!!.querySkuDetailsAsync(skuDetailsParamsBuilder.build()) { billingResult: BillingResult, list: List<SkuDetails>? ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                for (skuDetails in list!!) {
                    skuDetailsMap[skuDetails.sku] = skuDetails
                }
                launchBilling()
            } else {
                error("Error while getting sku details " + billingResult.debugMessage)
            }
        }
    }

    private fun launchBilling() {
        /**
        if (GlobalEnvSetting.isHms()) {
            val req = PurchaseIntentReq().apply {
                productId = PreferencesHelper.PRO_VERSION_HMS
                priceType = 1
            }
            Iap.getIapClient(activity).createPurchaseIntent(req)
                    .addOnSuccessListener { purchaseIntentResult: PurchaseIntentResult ->
                        if (purchaseIntentResult.status.hasResolution()) {
                            try {
                                // 6666 is an int constant defined by the developer.
                                purchaseIntentResult.status.startResolutionForResult(activity, 6666)
                            } catch (exp: IntentSender.SendIntentException) {
                            }
                        }
                    }
        } else {
            val billingFlowParams = BillingFlowParams.newBuilder()
                    .setSkuDetails(skuDetailsMap[PreferencesHelper.PRO_VERSION]!!)
                    .build()
            billingClient!!.launchBillingFlow(activity, billingFlowParams)
        }
        **/
    }

    private fun payComplete() {
        val preferences = PreferenceManager.getDefaultSharedPreferences(activity)
        preferences.edit()
                .putBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, true)
                .apply()
        raiseListener(true)
        destroyBillingClient()
    }

    private fun error(message: String) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
        raiseListener(false)
        destroyBillingClient()
    }

    private fun destroyBillingClient() {
        billingClient?.endConnection()
    }

    private fun raiseListener(purchased: Boolean) {
        purchaseListener?.onPurchase(purchased)
    }
}