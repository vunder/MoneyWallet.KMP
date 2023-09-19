package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.util.Log
import android.view.View
import android.widget.Toast
import com.google.android.material.snackbar.Snackbar
import com.huawei.hms.iap.Iap
import com.huawei.hms.iap.IapApiException
import com.huawei.hms.iap.IapClient
import com.huawei.hms.iap.entity.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.core.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.core.helpers.fillOSProperties
import ru.alexeystarchikov.moneywallet.synchronization.domain.SyncInfo
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.HuaweiPurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import java.io.Closeable
import java.lang.ref.WeakReference

class SubscriptionHelper(
    private val purchaseService: PurchaseService,
    private val licenseService: LicenseService,
    private val authWrapper: AuthLayerWrapper,
    private val scope: CoroutineScope
) : Closeable {
    private var showProgressHandler: ((String) -> Unit)? = null
    private var hideProgressHandler: (() -> Unit)? = null
    private var errorHandler: (() -> Unit)? = null
    private var weakActivity: WeakReference<Activity>? = null
    private var weakView: WeakReference<View>? = null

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
        weakActivity = WeakReference(activity)
        weakView = WeakReference(view)
        Iap.getIapClient(activity)
            .isEnvReady
            .addOnSuccessListener {
                val req = OwnedPurchasesReq().apply {
                    priceType = IapClient.PriceType.IN_APP_SUBSCRIPTION
                }
                Iap.getIapClient(activity).obtainOwnedPurchases(req)
                    .addOnSuccessListener { pr: OwnedPurchasesResult ->
                        var purchased = false
                        if (pr.status.isSuccess && pr.itemList.contains(SyncInfo.HUAWEI_SUBSCRIPTION_ID)) {
                            val index = pr.itemList.indexOf(SyncInfo.HUAWEI_SUBSCRIPTION_ID)
                            val iapData = InAppPurchaseData(pr.inAppPurchaseDataList[index])
                            purchased =
                                iapData.purchaseState == InAppPurchaseData.PurchaseState.PURCHASED

                            if (purchased)
                                huaweiPayComplete(
                                    activity,
                                    pr.inAppPurchaseDataList[index],
                                    pr.inAppSignature[index],
                                    iapData.price == 0L || iapData.productId == PreferencesHelper.PRO_VERSION_HMS
                                )
                        }
                        if (!purchased) {
                            launchHuaweiBilling(activity)
                        }
                    }
                    .addOnFailureListener {
                        error(activity, "Error getting current purchases")
                        val properties =
                            hashMapOf<String, String>().apply { fillOSProperties(activity) }
                        CrashesHelper.logError(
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
                            e.status.startResolutionForResult(
                                activity,
                                111
                            )//Constant.REQUEST_CODE_LOGIN)
                        } catch (ex: IntentSender.SendIntentException) {
                            error(activity, "Cannot access AppGallery (${e.status.statusCode}: ${e.status.errorString})")
                            val properties = hashMapOf(
                                "SourceStatusCode" to e.statusCode.toString(),
                                "SourceStatusErrorString" to e.status.errorString,
                                "SourceStatusStatusMessage" to e.status.statusMessage,
                            ).apply { fillOSProperties(activity) }
                            CrashesHelper.logError(
                                e,
                                "SynchronizationPreferenceFragment.getIapClient.isEnvReady_resolution",
                                properties
                            )
                        }
                    } else {
                        when (e.status.statusCode) {
                            OrderStatusCode.ORDER_HWID_NOT_LOGIN -> {
                                error(activity, "You have to login to Huawei AppGallery account (${e.status.statusCode}: ${e.status.errorString})")
                            }
                            OrderStatusCode.ORDER_ACCOUNT_AREA_NOT_SUPPORTED -> {
                                error(activity, "This is unavailable in your country/region (${e.status.statusCode}: ${e.status.errorString})")
                            }
                            else -> {
                                error(activity, "Cannot access AppGallery (${e.status.statusCode}: ${e.status.errorString})")
                                val properties = hashMapOf(
                                    "Source" to "SynchronizationPreferenceFragment.getIapClient.isEnvReady_unknown",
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
                    error(activity, "Cannot access AppGallery (${e.message})")
                    val properties =
                        hashMapOf<String, String>().apply { fillOSProperties(activity) }
                    CrashesHelper.logError(
                        e,
                        "SynchronizationPreferenceFragment.getIapClient.isEnvReady",
                        properties
                    )
                }
            }
    }

    private fun launchHuaweiBilling(activity: Activity) {
        val req = PurchaseIntentReq().apply {
            productId = SyncInfo.HUAWEI_SUBSCRIPTION_ID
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
                        ).apply { fillOSProperties(activity) }
                        CrashesHelper.logError(
                            exp,
                            "SynchronizationPreferenceFragment.startResolutionForResult",
                            properties
                        )
                    }
                }
            }
            .addOnFailureListener { e ->
                CrashesHelper.logError(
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
            licenseService.refreshLicenceStatus(context)
        }
    }

    fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        Log.d("HMS", data?.extras?.keySet()?.joinToString(",") { "$it=${data.extras?.get(it)}" }
            ?: "")

        if (requestCode == 6666) {
            if (data == null) {
                Toast.makeText(weakActivity?.get(), "No data", Toast.LENGTH_LONG).show()
                return
            }
            val purchaseResultInfo =
                Iap.getIapClient(weakActivity?.get()).parsePurchaseResultInfoFromIntent(data)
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
                        weakActivity?.get()!!,
                        inAppPurchaseData,
                        inAppPurchaseDataSignature,
                        iapData.price == 0L || iapData.productId == PreferencesHelper.PRO_VERSION_HMS
                    )
                }
                OrderStatusCode.ORDER_STATE_CANCEL -> {
                    // Cancelled purchase
                    Toast.makeText(
                        weakActivity?.get(),
                        "You've cancelled the purchase process",
                        Toast.LENGTH_LONG
                    ).show()
                }
                else -> {
                    Toast.makeText(
                        weakActivity?.get(),
                        "Unknown result code ${purchaseResultInfo.returnCode} (${purchaseResultInfo.errMsg})",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        } else if (requestCode == 111 && data?.extras?.getInt("returnCode") == 0) {
            //After correct Huawei sign-in re-starting payment flow
            launchBilling(weakActivity?.get()!!, weakView?.get()!!)
        }
    }

    override fun close() {
        weakActivity?.clear()
        weakActivity = null
        weakView?.clear()
        weakView = null
    }

    private fun error(activity: Activity, message: String) {
        Snackbar.make(
            activity.findViewById<View>(android.R.id.content).rootView,
            message,
            Snackbar.LENGTH_LONG
        ).show()
    }
}
