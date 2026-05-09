package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.util.Log
import com.huawei.hms.iap.Iap
import com.huawei.hms.iap.IapApiException
import com.huawei.hms.iap.IapClient
import com.huawei.hms.iap.entity.InAppPurchaseData
import com.huawei.hms.iap.entity.OrderStatusCode
import com.huawei.hms.iap.entity.OwnedPurchasesReq
import com.huawei.hms.iap.entity.OwnedPurchasesResult
import com.huawei.hms.iap.entity.PurchaseIntentReq
import com.huawei.hms.iap.entity.PurchaseIntentResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.AndroidApp
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.AndroidSubscriptionHelper
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.synchronization.domain.SyncInfo
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.HuaweiPurchaseModel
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
        close()
        Iap.getIapClient(context)
            .isEnvReady
            .addOnSuccessListener {
                val req = OwnedPurchasesReq().apply {
                    priceType = IapClient.PriceType.IN_APP_SUBSCRIPTION
                }
                Iap.getIapClient(context).obtainOwnedPurchases(req)
                    .addOnSuccessListener { pr: OwnedPurchasesResult ->
                        var purchased = false
                        if (pr.status.isSuccess && pr.itemList.contains(SyncInfo.HUAWEI_SUBSCRIPTION_ID)) {
                            val index = pr.itemList.indexOf(SyncInfo.HUAWEI_SUBSCRIPTION_ID)
                            val iapData = InAppPurchaseData(pr.inAppPurchaseDataList[index])
                            purchased =
                                iapData.purchaseState == InAppPurchaseData.PurchaseState.PURCHASED

                            if (purchased)
                                huaweiPayComplete(
                                    context,
                                    pr.inAppPurchaseDataList[index],
                                    pr.inAppSignature[index],
                                    iapData.price == 0L// || iapData.productId == PreferencesHelper.PRO_VERSION_HMS
                                )
                        }
                        if (!purchased) {
                            launchHuaweiBilling()
                        }
                    }
                    .addOnFailureListener {
                        onError("Error getting current purchases")
                        val properties =
                            hashMapOf<String, String>().apply { fillOSProperties(context) }
                        crashLogger.logError(
                            it,
                            "SynchronizationPreferenceFragment.getIapClient.obtainOwnedPurchases",
                            properties
                        )
                    }
            }
            .addOnFailureListener { e ->
                if (e is IapApiException) {
                    if (e.status.hasResolution()) {
                        try {
                            (context.applicationContext as AndroidApp).activity?.let { activity ->
                                e.status.startResolutionForResult(
                                    activity,
                                    111
                                )//Constant.REQUEST_CODE_LOGIN)
                            }
                        } catch (ex: IntentSender.SendIntentException) {
                            onError("Cannot access AppGallery (${e.status.statusCode}: ${e.status.errorString})")
                            val properties = hashMapOf(
                                "SourceStatusCode" to e.statusCode.toString(),
                                "SourceStatusErrorString" to e.status.errorString,
                                "SourceStatusStatusMessage" to e.status.statusMessage,
                            ).apply { fillOSProperties(context) }
                            crashLogger.logError(
                                e,
                                "SynchronizationPreferenceFragment.getIapClient.isEnvReady_resolution",
                                properties
                            )
                        }
                    } else {
                        when (e.status.statusCode) {
                            OrderStatusCode.ORDER_HWID_NOT_LOGIN -> {
                                onError("You have to login to Huawei AppGallery account (${e.status.statusCode}: ${e.status.errorString})")
                            }

                            OrderStatusCode.ORDER_ACCOUNT_AREA_NOT_SUPPORTED -> {
                                onError("This is unavailable in your country/region (${e.status.statusCode}: ${e.status.errorString})")
                            }

                            else -> {
                                onError("Cannot access AppGallery (${e.status.statusCode}: ${e.status.errorString})")
                                val properties = hashMapOf(
                                    "Source" to "SynchronizationPreferenceFragment.getIapClient.isEnvReady_unknown",
                                    "StatusCode" to e.status.statusCode.toString(),
                                    "ErrorString" to e.status.errorString,
                                    "StatusMessage" to e.status.statusMessage,
                                    "HasResolution" to e.status.hasResolution().toString(),
                                ).apply { fillOSProperties(context) }
                                crashLogger.logError(e, properties)
                            }
                        }
                    }
                } else {
                    onError("Cannot access AppGallery (${e.message})")
                    val properties =
                        hashMapOf<String, String>().apply { fillOSProperties(context) }
                    crashLogger.logError(
                        e,
                        "SynchronizationPreferenceFragment.getIapClient.isEnvReady",
                        properties
                    )
                }
            }
    }

    private fun launchHuaweiBilling() {
        val req = PurchaseIntentReq().apply {
            productId = SyncInfo.HUAWEI_SUBSCRIPTION_ID
            priceType = IapClient.PriceType.IN_APP_SUBSCRIPTION
        }
        Iap.getIapClient(context).createPurchaseIntent(req)
            .addOnSuccessListener { purchaseIntentResult: PurchaseIntentResult ->
                if (purchaseIntentResult.status.hasResolution()) {
                    try {
                        // 6666 is an int constant defined by the developer.
                        (context.applicationContext as AndroidApp).activity?.let { activity ->
                            purchaseIntentResult.status.startResolutionForResult(activity, 6666)
                        }
                    } catch (exp: IntentSender.SendIntentException) {
                        val properties = hashMapOf(
                            "StatusReturnCode" to purchaseIntentResult.returnCode.toString(),
                            "StatusErrMsg" to purchaseIntentResult.errMsg,
                            "StatusErrorString" to purchaseIntentResult.status.errorString,
                            "StatusStatusMessage" to purchaseIntentResult.status.statusMessage,
                        ).apply { fillOSProperties(context) }
                        crashLogger.logError(
                            exp,
                            "SynchronizationPreferenceFragment.startResolutionForResult",
                            properties
                        )
                    }
                }
            }
            .addOnFailureListener { e ->
                crashLogger.logError(
                    e,
                    "SynchronizationPreferenceFragment.launchHuaweiBilling.createPurchaseIntent"
                )
            }
    }

    private fun huaweiPayComplete(
        context: Context,
        purchaseData: String,
        purchaseSignature: String,
        isFree: Boolean
    ) {
        showProgressHandler?.invoke(context.getString(R.string.prefs_sync_license_finishing_huawei_purchase))

        scope.launch {
            val response = purchaseService.huaweiPurchase(
                authWrapper.authHeader,
                HuaweiPurchaseModel(purchaseData, purchaseSignature, isFree)
            )
            delay(1000)
            hideProgressHandler?.invoke()
            if (!response.succeed)
                errorHandler?.invoke()
            licenseService.refreshLicenceStatus()
        }
    }

    override fun onActivityResult(requestCode: Int, data: Intent?) {
        Log.d("HMS", data?.extras?.keySet()?.joinToString(",") { "$it=${data.extras?.get(it)}" }
            ?: "")

        if (requestCode == 6666) {
            if (data == null) {
                Log.w("", "No data")
                return
            }

            val purchaseResultInfo =
                Iap.getIapClient(context).parsePurchaseResultInfoFromIntent(data)
            val inAppPurchaseData = purchaseResultInfo.inAppPurchaseData
            val inAppPurchaseDataSignature = purchaseResultInfo.inAppDataSignature
            when (purchaseResultInfo.returnCode) {
//                OrderStatusCode.ORDER_STATE_CANCEL -> {
//                }
//                OrderStatusCode.ORDER_STATE_FAILED -> {
//                }
                OrderStatusCode.ORDER_PRODUCT_OWNED, OrderStatusCode.ORDER_STATE_SUCCESS -> {
                    // pay success
                    val iapData = InAppPurchaseData(inAppPurchaseData)
                    huaweiPayComplete(
                        context,
                        inAppPurchaseData,
                        inAppPurchaseDataSignature,
                        iapData.price == 0L// || iapData.productId == PreferencesHelper.PRO_VERSION_HMS
                    )
                }

                OrderStatusCode.ORDER_STATE_CANCEL -> {
                    // Cancelled purchase
                    GlobalBus.post(
                        ShowSnackbarMessageEvent(
                            message = "You've cancelled the purchase process"
                        )
                    )
                }

                else -> {
                    GlobalBus.post(
                        ShowSnackbarMessageEvent(
                            message = "Unknown result code ${purchaseResultInfo.returnCode} (${purchaseResultInfo.errMsg})"
                        )
                    )
                }
            }
        } else if (requestCode == 111 && data?.extras?.getInt("returnCode") == 0) {
            //After correct Huawei sign-in re-starting payment flow
            launchBilling {}
        }
    }

    @Suppress("UNUSED_PARAMETER")
    override fun onNewIntent(intent: Intent?) {
    }

    override fun close() {
    }
}
