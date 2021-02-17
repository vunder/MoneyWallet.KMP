package ru.alexeystarchikov.moneywallet.preferences

import android.content.Intent
import android.content.IntentSender
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import com.huawei.hms.iap.*
import com.huawei.hms.iap.entity.*
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.content.*
import io.ktor.http.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.cloud.OneDriveClientWrapper
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.fillOSProperties
import javax.inject.Inject

class SynchronizationPreferenceFragment : PreferenceFragmentCompat() {
    @Inject
    lateinit var mWrapper: OneDriveClientWrapper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
    }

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
        Iap.getIapClient(activity)
                .isEnvReady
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
                                        payComplete(pr.inAppPurchaseDataList[index], pr.inAppSignature[index], iapData.price == 0L)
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

//    data class HuaweiPurchaseModel(
//            val purchaseData: String,
//            val dataSignature: String,
//            val isFree: Boolean
//    )

    private fun payComplete(purchaseData: String, purchaseSignature: String, isFree: Boolean) {
        Toast.makeText(requireContext(), "Pay complete", Toast.LENGTH_LONG).show()

        val url = "https://money-wallet.net/purchase-api/purchase/huawei"
        val payload = "{\"purchaseData\": \"$purchaseData\", \"dataSignature\": \"$purchaseSignature\", \"isFree\": \"${if (isFree) "true" else "false"}\"}"

        //io.ktor.client.features.json.defaultSerializer().write()
        lifecycleScope.launch(Dispatchers.IO) {
            HttpClient {
//                install(JsonFeature) {
//                    serializer = GsonSerializer {
//                        // Configurable .GsonBuilder
//                        serializeNulls()
//                        disableHtmlEscaping()
//                    }
//                }
//                install(Logging) {
//                    logger = Logger.DEFAULT
//                    level = LogLevel.ALL
//                }
            }.use {
                val response: String = it.post(url) {
                    header("Authorization", "Bearer ${mWrapper.token}")
                    body = TextContent(payload, ContentType.Application.Json)
                }
                println("Response : $response")
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)

        Log.d("HMS", data?.extras?.keySet()?.joinToString(",") { "$it=${data.extras?.get(it)}" }
                ?: "")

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
                OrderStatusCode.ORDER_PRODUCT_OWNED, OrderStatusCode.ORDER_STATE_SUCCESS -> {
                    // pay success.
                    payComplete(inAppPurchaseData, inAppPurchaseDataSignature, true)
                }
                OrderStatusCode.ORDER_STATE_CANCEL -> {
                    // Cancelled purchase
                    Toast.makeText(requireContext(), "You've cancelled the purchase process", Toast.LENGTH_LONG).show()
                }
                else -> {
                    Toast.makeText(requireContext(), "Unknown result code ${purchaseResultInfo.returnCode} (${purchaseResultInfo.errMsg})", Toast.LENGTH_LONG).show()
                }
            }
        } else if (requestCode == 111 && data?.extras?.getInt("returnCode") == 0) {
            //After correct Huawei sign-in re-starting payment flow
            createHuaweiBilling()
        }
    }

    private fun error(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    }
}
