package ru.alexeystarchikov.moneywallet.preferences

import android.content.Intent
import android.content.IntentSender
import android.os.Bundle
import android.widget.Toast
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import com.huawei.hms.iap.*
import com.huawei.hms.iap.entity.*
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.fillOSProperties

class SynchronizationPreferenceFragment : PreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences_synchronization, rootKey)
    }

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        if (preference.key == "buy") {
            createHuaweiBilling()
        }
        return super.onPreferenceTreeClick(preference)
    }

    private val subscriptionId = "sync_test_subscription_week"

    private fun createHuaweiBilling(startPurchase: Boolean = true) {
        Iap.getIapClient(activity).isEnvReady
                .addOnSuccessListener {
                    val req = OwnedPurchasesReq().apply {
                        priceType = IapClient.PriceType.IN_APP_SUBSCRIPTION
                    }
                    Iap.getIapClient(activity).obtainOwnedPurchases(req)
                            .addOnSuccessListener { pr: OwnedPurchasesResult ->
                                var purchased = false
                                if (pr.status.isSuccess && pr.itemList.contains(subscriptionId)) {
                                    val index = pr.itemList.indexOf(subscriptionId)
                                    val iapData = InAppPurchaseData(pr.inAppPurchaseDataList[index])
                                    purchased = iapData.purchaseState == InAppPurchaseData.PurchaseState.PURCHASED
                                    if (purchased)
                                        payComplete(pr.inAppPurchaseDataList[index], pr.inAppSignature[index])
                                }
                                if (!purchased && startPurchase) {
                                    launchHuaweiBilling()
                                }
                            }
                            .addOnFailureListener {
                                error("Error getting current purchases")
                                val properties = hashMapOf<String, String>().apply { fillOSProperties(requireActivity()) }
                                CrashesHelper.logError(it, "BillingHelper.getIapClient.obtainOwnedPurchases", properties)
                            }
                }
                .addOnFailureListener { e ->
                    if (e is IapApiException) {
                        if (e.status.hasResolution()) {
                            try {
                                e.status.startResolutionForResult(this.activity, 111)//Constant.REQUEST_CODE_LOGIN)
                            } catch (ex: IntentSender.SendIntentException) {
                                error("Cannot access AppGallery (${e.status.statusCode}: ${e.status.errorString})")
                                val properties = hashMapOf(
                                        "SourceStatusCode" to e.statusCode.toString(),
                                        "SourceStatusErrorString" to e.status.errorString,
                                        "SourceStatusStatusMessage" to e.status.statusMessage,
                                ).apply { fillOSProperties(requireActivity()) }
                                CrashesHelper.logError(e, "BillingHelper.getIapClient.isEnvReady_resolution", properties)
                            }
                        } else {
                            when (e.status.statusCode) {
                                OrderStatusCode.ORDER_HWID_NOT_LOGIN -> {
                                    error("I have to login to Huawei AppGallery account (${e.status.statusCode}: ${e.status.errorString})")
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
                                    ).apply { fillOSProperties(requireActivity()) }
                                    CrashesHelper.logError(e, properties)
                                }
                            }
                        }
                    } else {
                        error("Cannot access AppGallery (${e.message})")
                        val properties = hashMapOf<String, String>().apply { fillOSProperties(requireActivity()) }
                        CrashesHelper.logError(e, "BillingHelper.getIapClient.isEnvReady", properties)
                    }
                }
    }

    private fun launchHuaweiBilling() {
        val req = PurchaseIntentReq().apply {
            productId = subscriptionId
            priceType = IapClient.PriceType.IN_APP_SUBSCRIPTION
        }
        Iap.getIapClient(activity).createPurchaseIntent(req)
                .addOnSuccessListener { purchaseIntentResult: PurchaseIntentResult ->
                    if (purchaseIntentResult.status.hasResolution()) {
                        try {
                            // 6666 is an int constant defined by the developer.
                            purchaseIntentResult.status.startResolutionForResult(activity, 6666)
                        } catch (exp: IntentSender.SendIntentException) {
                            val properties = hashMapOf(
                                    "StatusReturnCode" to purchaseIntentResult.returnCode.toString(),
                                    "StatusErrMsg" to purchaseIntentResult.errMsg,
                                    "StatusErrorString" to purchaseIntentResult.status.errorString,
                                    "StatusStatusMessage" to purchaseIntentResult.status.statusMessage,
                            ).apply { fillOSProperties(requireActivity()) }
                            CrashesHelper.logError(exp, "BillingHelper.startResolutionForResult", properties)
                        }
                    }
                }
    }

    private fun payComplete(data: String, signature: String) {
        Toast.makeText(requireContext(), "Pay complete", Toast.LENGTH_LONG).show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 6666) {
            if (data == null) {
                Toast.makeText(requireContext(), "No data", Toast.LENGTH_LONG).show()
                return
            }
            val purchaseResultInfo = Iap.getIapClient(activity).parsePurchaseResultInfoFromIntent(data)
            val inAppPurchaseData = purchaseResultInfo.inAppPurchaseData
            val inAppPurchaseDataSignature = purchaseResultInfo.inAppDataSignature
            when (purchaseResultInfo.returnCode) {
//                OrderStatusCode.ORDER_STATE_CANCEL -> {
//                }
//                OrderStatusCode.ORDER_STATE_FAILED -> {
//                }
                OrderStatusCode.ORDER_PRODUCT_OWNED -> payComplete(inAppPurchaseData, inAppPurchaseDataSignature)
                OrderStatusCode.ORDER_STATE_SUCCESS -> {
                    // pay success.
                    payComplete(inAppPurchaseData, inAppPurchaseDataSignature)
                }
                else -> {
                    Toast.makeText(requireContext(), "Unknown result code ${purchaseResultInfo.returnCode} (${purchaseResultInfo.errMsg})", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun error(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    }
}
