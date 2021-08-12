package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.Intent
import android.content.IntentSender.SendIntentException
import android.view.View
import com.google.android.material.snackbar.Snackbar
import com.huawei.hms.iap.Iap
import com.huawei.hms.iap.IapApiException
import com.huawei.hms.iap.IapClient
import com.huawei.hms.iap.entity.*
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.fillOSProperties

class BillingHelper(
    private val activity: Activity
) {
    private var purchaseListener: ((purchased: Boolean) -> Unit)? = null

    fun setOnPurchaseListener(listener: ((purchased: Boolean) -> Unit)?): BillingHelper {
        purchaseListener = listener
        return this
    }

    fun checkPurchase() {
        createHuaweiBilling(false)
    }

    fun purchaseProVersion() {
        createHuaweiBilling()
    }

    fun onActivityResult(requestCode: Int, data: Intent?) {
        if (requestCode == 6666) {
            if (data == null) {
                raiseListener(false)
                return
            }
            val purchaseResultInfo =
                Iap.getIapClient(activity).parsePurchaseResultInfoFromIntent(data)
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
                else -> {
                    raiseListener(false)
                }
            }
        } else if ((requestCode == 111 || requestCode == 110) && data?.extras?.getInt("returnCode") == 0) {
            //After correct Huawei sign-in re-starting payment flow
            createHuaweiBilling(requestCode == 111)
        }
    }

    private fun createHuaweiBilling(startPurchase: Boolean = true) {
        Iap.getIapClient(activity).isEnvReady
            .addOnSuccessListener {
                val req = OwnedPurchasesReq().apply {
                    priceType = IapClient.PriceType.IN_APP_NONCONSUMABLE
                }
                Iap.getIapClient(activity).obtainOwnedPurchases(req)
                    .addOnSuccessListener { pr: OwnedPurchasesResult ->
                        var purchased = false
                        if (pr.status.isSuccess && pr.itemList.contains(PreferencesHelper.PRO_VERSION_HMS)) {
                            val index = pr.itemList.indexOf(PreferencesHelper.PRO_VERSION_HMS)
                            val iapData = InAppPurchaseData(pr.inAppPurchaseDataList[index])
                            purchased =
                                iapData.purchaseState == InAppPurchaseData.PurchaseState.PURCHASED
                        }
                        if (purchased) {
                            payComplete()
                        } else if (startPurchase) {
                            launchHuaweiBilling()
                        }
                    }
                    .addOnFailureListener {
                        error("Error getting current purchases")
                        val properties =
                            hashMapOf<String, String>().apply { fillOSProperties(activity) }
                        CrashesHelper.logError(
                            it,
                            "BillingHelper.getIapClient.obtainOwnedPurchases",
                            properties
                        )
                    }
            }
            .addOnFailureListener { e ->
                if (e is IapApiException) {
                    if (e.status.hasResolution()) {
                        try {
                            e.status.startResolutionForResult(
                                this.activity,
                                if (startPurchase) 111 else 110
                            )//Constant.REQUEST_CODE_LOGIN)
                        } catch (ex: SendIntentException) {
                            error("Cannot access AppGallery (${e.status.statusCode}: ${e.status.errorString})")
                            val properties = hashMapOf(
                                "SourceStatusCode" to e.statusCode.toString(),
                                "SourceStatusErrorString" to e.status.errorString,
                                "SourceStatusStatusMessage" to e.status.statusMessage,
                            ).apply { fillOSProperties(activity) }
                            CrashesHelper.logError(
                                e,
                                "BillingHelper.getIapClient.isEnvReady_resolution",
                                properties
                            )
                        }
                    } else {
                        when (e.status.statusCode) {
                            OrderStatusCode.ORDER_HWID_NOT_LOGIN -> {
                                error("You have to login to Huawei AppGallery account (${e.status.statusCode}: ${e.status.errorString})")
                            }
                            OrderStatusCode.ORDER_ACCOUNT_AREA_NOT_SUPPORTED -> {
                                error("This is unavailable in your country/region (${e.status.statusCode}: ${e.status.errorString})")
                            }
                            else -> {
                                error("Cannot access AppGallery (${e.status.statusCode}: ${e.status.errorString})")
                                val properties = hashMapOf(
                                    "Source" to "BillingHelper.getIapClient.isEnvReady_unknown",
                                    "StatusCode" to e.status.statusCode.toString(),
                                    "ErrorString" to e.status.errorString,
                                    "StatusMessage" to e.status.statusMessage,
                                    "HasResolution" to e.status.hasResolution().toString(),
                                ).apply { fillOSProperties(activity) }
                                CrashesHelper.logError(e, properties)
                            }
                        }
                    }
                } else {
                    error("Cannot access AppGallery (${e.message})")
                    val properties =
                        hashMapOf<String, String>().apply { fillOSProperties(activity) }
                    CrashesHelper.logError(e, "BillingHelper.getIapClient.isEnvReady", properties)
                }
            }
    }

    private fun launchHuaweiBilling() {
        val req = PurchaseIntentReq().apply {
            productId = PreferencesHelper.PRO_VERSION_HMS
            priceType = IapClient.PriceType.IN_APP_NONCONSUMABLE
        }
        Iap.getIapClient(activity).createPurchaseIntent(req)
            .addOnSuccessListener { purchaseIntentResult: PurchaseIntentResult ->
                if (purchaseIntentResult.status.hasResolution()) {
                    try {
                        // 6666 is an int constant defined by the developer.
                        purchaseIntentResult.status.startResolutionForResult(activity, 6666)
                    } catch (exp: SendIntentException) {
                        val properties = hashMapOf(
                            "StatusReturnCode" to purchaseIntentResult.returnCode.toString(),
                            "StatusErrMsg" to purchaseIntentResult.errMsg,
                            "StatusErrorString" to purchaseIntentResult.status.errorString,
                            "StatusStatusMessage" to purchaseIntentResult.status.statusMessage,
                        ).apply { fillOSProperties(activity) }
                        CrashesHelper.logError(
                            exp,
                            "BillingHelper.startResolutionForResult",
                            properties
                        )
                    }
                }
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
