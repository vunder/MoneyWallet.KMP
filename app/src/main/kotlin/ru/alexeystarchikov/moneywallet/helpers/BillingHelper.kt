package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.IntentSender.SendIntentException
import android.net.Uri
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.preference.PreferenceManager
import com.android.billingclient.api.*
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.material.snackbar.Snackbar
import com.huawei.hms.api.HuaweiApiAvailability
import com.huawei.hms.iap.Iap
import com.huawei.hms.iap.IapApiException
import com.huawei.hms.iap.IapClient
import com.huawei.hms.iap.entity.*
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.data.source.availability.EmuiDataSource
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceType
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import java.util.*

class BillingHelper(
        private val activity: Activity,
        private val selectMobileServiceType: SelectMobileServiceType
) : PurchasesUpdatedListener {
    private var purchaseListener: ((purchased: Boolean) -> Unit)? = null
    private var googleBillingClient: BillingClient? = null
    private val googleSkuDetailsMap: MutableMap<String, SkuDetails> = HashMap()

    fun setOnPurchaseListener(listener: ((purchased: Boolean) -> Unit)?): BillingHelper {
        purchaseListener = listener
        return this
    }

    fun checkPurchase() {
        selectMobileServiceType(SelectMobileServiceType.Case.Store)
                .toSingle()
                .subscribe({
                    if (it == MobileServiceType.Google)
                        createGoogleBilling(false)
                    else if (it == MobileServiceType.Huawei)
                        createHuaweiBilling(false)
                }, {
                    CrashesHelper.logError(it, "BillingHelper.checkPurchase.selectMobileServiceType")
                    AlertDialog.Builder(activity)
                            .setTitle(R.string.transaction_set_location)
                            .setMessage(activity.getString(R.string.mobile_services_select_error, activity.getString(R.string.mobile_services_store)))
                            .setPositiveButton(R.string.dialog_ok, null)
                            .show()
                })
    }

    fun purchaseProVersion() {
        selectMobileServiceType(SelectMobileServiceType.Case.Store)
                .toSingle()
                .subscribe({
                    if (it == MobileServiceType.Google)
                        createGoogleBilling()
                    else if (it == MobileServiceType.Huawei)
                        createHuaweiBilling()
                }, {
                    CrashesHelper.logError(it, "BillingHelper.purchaseProVersion.selectMobileServiceType")
                    AlertDialog.Builder(activity)
                            .setTitle(R.string.transaction_set_location)
                            .setMessage(activity.getString(R.string.mobile_services_select_error, activity.getString(R.string.mobile_services_store)))
                            .setPositiveButton(R.string.dialog_ok, null)
                            .show()
                })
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
                    var purchased = false
                    val purchasesResult = googleBillingClient!!.queryPurchases(BillingClient.SkuType.INAPP)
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
                    } else if (startPurchase) {
                        querySkuDetails()
                    }
                } else if (billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE) {
                    Snackbar.make(activity.findViewById<View>(android.R.id.content).rootView, R.string.prefs_purchase_google_error, Snackbar.LENGTH_LONG)
                            .setAction(R.string.prefs_purchase_google_sign_in) {
                                val appPackageName: String = activity.packageName // getPackageName() from Context or Activity object
                                try {
                                    activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$appPackageName")))
                                } catch (anfe: ActivityNotFoundException) {
                                    activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$appPackageName")))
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
        val skuDetailsParamsBuilder = SkuDetailsParams.newBuilder()
        val skuList: MutableList<String> = ArrayList()
        skuList.add(PreferencesHelper.PRO_VERSION)
        skuDetailsParamsBuilder.setSkusList(skuList).setType(BillingClient.SkuType.INAPP)
        googleBillingClient!!.querySkuDetailsAsync(skuDetailsParamsBuilder.build()) { billingResult: BillingResult, list: List<SkuDetails>? ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                for (skuDetails in list!!) {
                    googleSkuDetailsMap[skuDetails.sku] = skuDetails
                }
                launchGoogleBilling()
            } else {
                error("Error while getting sku details " + billingResult.debugMessage)
            }
        }
    }

    private fun launchGoogleBilling() {
        val billingFlowParams = BillingFlowParams.newBuilder()
                .setSkuDetails(googleSkuDetailsMap[PreferencesHelper.PRO_VERSION]!!)
                .build()
        googleBillingClient!!.launchBillingFlow(activity, billingFlowParams)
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
                                    purchased = iapData.purchaseState == InAppPurchaseData.PurchaseState.PURCHASED
                                }
                                if (purchased) {
                                    payComplete()
                                } else if (startPurchase) {
                                    launchHuaweiBilling()
                                }
                            }
                            .addOnFailureListener {
                                error("Error getting current purchases")
                                val properties = hashMapOf(
                                        "EmuiApiLevel" to EmuiDataSource().getEmuiApiLevel().blockingGet(-1).toString(),
                                        "InstallerPackageName" to (activity.packageManager.getInstallerPackageName(activity.packageName) ?: ""),
                                        "MANUFACTURER" to android.os.Build.MANUFACTURER,
                                        "isGooglePlayServicesAvailable" to GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(activity).toString(),
                                        "getClientVersion" to GoogleApiAvailability.getInstance().getClientVersion(activity).toString(),
                                        "GOOGLE_PLAY_SERVICES_PACKAGE" to GoogleApiAvailability.GOOGLE_PLAY_SERVICES_PACKAGE,
                                        "GOOGLE_PLAY_STORE_PACKAGE" to GoogleApiAvailability.GOOGLE_PLAY_STORE_PACKAGE,
                                        "GOOGLE_PLAY_SERVICES_VERSION_CODE" to GoogleApiAvailability.GOOGLE_PLAY_SERVICES_VERSION_CODE.toString(),
                                        "isHuaweiMobileServicesAvailable" to HuaweiApiAvailability.getInstance().isHuaweiMobileServicesAvailable(activity).toString()
                                )
                                CrashesHelper.logError(it, "BillingHelper.getIapClient.obtainOwnedPurchases", properties)
                            }
                }
                .addOnFailureListener { e ->
                    if (e is IapApiException) {
                        if (e.status.hasResolution()) {
                            try {
                                e.status.startResolutionForResult(this.activity, 111)//Constant.REQUEST_CODE_LOGIN)
                            } catch (ex: SendIntentException) {
                                error("Cannot access AppGallery (${e.status.statusCode}: ${e.status.errorString})")
                                val properties = hashMapOf(
                                        "EmuiApiLevel" to EmuiDataSource().getEmuiApiLevel().blockingGet(-1).toString(),
                                        "SourceStatusCode" to e.statusCode.toString(),
                                        "SourceStatusErrorString" to e.status.errorString,
                                        "SourceStatusStatusMessage" to e.status.statusMessage,
                                        "InstallerPackageName" to (activity.packageManager.getInstallerPackageName(activity.packageName) ?: ""),
                                        "MANUFACTURER" to android.os.Build.MANUFACTURER,
                                        "isGooglePlayServicesAvailable" to GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(activity).toString(),
                                        "getClientVersion" to GoogleApiAvailability.getInstance().getClientVersion(activity).toString(),
                                        "GOOGLE_PLAY_SERVICES_PACKAGE" to GoogleApiAvailability.GOOGLE_PLAY_SERVICES_PACKAGE,
                                        "GOOGLE_PLAY_STORE_PACKAGE" to GoogleApiAvailability.GOOGLE_PLAY_STORE_PACKAGE,
                                        "GOOGLE_PLAY_SERVICES_VERSION_CODE" to GoogleApiAvailability.GOOGLE_PLAY_SERVICES_VERSION_CODE.toString(),
                                        "isHuaweiMobileServicesAvailable" to HuaweiApiAvailability.getInstance().isHuaweiMobileServicesAvailable(activity).toString()
                                )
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
                                            "EmuiApiLevel" to EmuiDataSource().getEmuiApiLevel().blockingGet(-1).toString(),
                                            "InstallerPackageName" to (activity.packageManager.getInstallerPackageName(activity.packageName) ?: ""),
                                            "MANUFACTURER" to android.os.Build.MANUFACTURER,
                                            "isGooglePlayServicesAvailable" to GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(activity).toString(),
                                            "getClientVersion" to GoogleApiAvailability.getInstance().getClientVersion(activity).toString(),
                                            "GOOGLE_PLAY_SERVICES_PACKAGE" to GoogleApiAvailability.GOOGLE_PLAY_SERVICES_PACKAGE,
                                            "GOOGLE_PLAY_STORE_PACKAGE" to GoogleApiAvailability.GOOGLE_PLAY_STORE_PACKAGE,
                                            "GOOGLE_PLAY_SERVICES_VERSION_CODE" to GoogleApiAvailability.GOOGLE_PLAY_SERVICES_VERSION_CODE.toString(),
                                            "isHuaweiMobileServicesAvailable" to HuaweiApiAvailability.getInstance().isHuaweiMobileServicesAvailable(activity).toString()
                                    )
                                    CrashesHelper.logError(e, properties)
                                }
                            }
                        }
                    } else {
                        error("Cannot access AppGallery (${e.message})")
                        val properties = hashMapOf(
                                "EmuiApiLevel" to EmuiDataSource().getEmuiApiLevel().blockingGet(-1).toString(),
                                "InstallerPackageName" to (activity.packageManager.getInstallerPackageName(activity.packageName) ?: ""),
                                "MANUFACTURER" to android.os.Build.MANUFACTURER,
                                "isGooglePlayServicesAvailable" to GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(activity).toString(),
                                "getClientVersion" to GoogleApiAvailability.getInstance().getClientVersion(activity).toString(),
                                "GOOGLE_PLAY_SERVICES_PACKAGE" to GoogleApiAvailability.GOOGLE_PLAY_SERVICES_PACKAGE,
                                "GOOGLE_PLAY_STORE_PACKAGE" to GoogleApiAvailability.GOOGLE_PLAY_STORE_PACKAGE,
                                "GOOGLE_PLAY_SERVICES_VERSION_CODE" to GoogleApiAvailability.GOOGLE_PLAY_SERVICES_VERSION_CODE.toString(),
                                "isHuaweiMobileServicesAvailable" to HuaweiApiAvailability.getInstance().isHuaweiMobileServicesAvailable(activity).toString()
                        )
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
                                    "EmuiApiLevel" to EmuiDataSource().getEmuiApiLevel().blockingGet(-1).toString(),
                                    "StatusReturnCode" to purchaseIntentResult.returnCode.toString(),
                                    "StatusErrMsg" to purchaseIntentResult.errMsg,
                                    "StatusErrorString" to purchaseIntentResult.status.errorString,
                                    "StatusStatusMessage" to purchaseIntentResult.status.statusMessage,
                                    "InstallerPackageName" to (activity.packageManager.getInstallerPackageName(activity.packageName) ?: ""),
                                    "MANUFACTURER" to android.os.Build.MANUFACTURER,
                                    "isGooglePlayServicesAvailable" to GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(activity).toString(),
                                    "getClientVersion" to GoogleApiAvailability.getInstance().getClientVersion(activity).toString(),
                                    "GOOGLE_PLAY_SERVICES_PACKAGE" to GoogleApiAvailability.GOOGLE_PLAY_SERVICES_PACKAGE,
                                    "GOOGLE_PLAY_STORE_PACKAGE" to GoogleApiAvailability.GOOGLE_PLAY_STORE_PACKAGE,
                                    "GOOGLE_PLAY_SERVICES_VERSION_CODE" to GoogleApiAvailability.GOOGLE_PLAY_SERVICES_VERSION_CODE.toString(),
                                    "isHuaweiMobileServicesAvailable" to HuaweiApiAvailability.getInstance().isHuaweiMobileServicesAvailable(activity).toString()
                            )
                            CrashesHelper.logError(exp, "BillingHelper.startResolutionForResult", properties)
                        }
                    }
                }
    }

    private fun payComplete() {
        val preferences = PreferenceManager.getDefaultSharedPreferences(activity)
        preferences.edit()
                .putBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, true)
                .apply()
        raiseListener(true)
        destroyGoogleBillingClient()
    }

    private fun error(message: String) {
        Snackbar.make(activity.findViewById<View>(android.R.id.content).rootView, message, Snackbar.LENGTH_LONG).show()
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
