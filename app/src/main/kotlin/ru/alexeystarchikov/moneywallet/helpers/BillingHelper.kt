package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.widget.Toast
import androidx.preference.PreferenceManager
import com.android.billingclient.api.*
import java.util.*

class BillingHelper(private val activity: Activity) : PurchasesUpdatedListener {
    interface OnPurchaseListener {
        fun onPurchase(purchased: Boolean)
    }

    private var purchaseListener: OnPurchaseListener? = null
    private var billingClient: BillingClient? = null
    fun setOnPurchaseListener(listener: OnPurchaseListener?): BillingHelper {
        purchaseListener = listener
        return this
    }

    fun purchaseProVersion() {
        createBillingClient()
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

    private val skuDetailsMap: MutableMap<String, SkuDetails> = HashMap()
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
        val billingFlowParams = BillingFlowParams.newBuilder()
                .setSkuDetails(skuDetailsMap[PreferencesHelper.PRO_VERSION]!!)
                .build()
        billingClient!!.launchBillingFlow(activity, billingFlowParams)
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
        if (billingClient == null) return
        billingClient!!.endConnection()
        billingClient = null
    }

    private fun raiseListener(purchased: Boolean) {
        if (purchaseListener != null) purchaseListener!!.onPurchase(purchased)
    }
}