package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.android.billingclient.api.*
import com.google.gson.GsonBuilder
import com.huawei.hms.iap.Iap
import com.huawei.hms.iap.IapClient
import com.huawei.hms.iap.entity.InAppPurchaseData
import com.huawei.hms.iap.entity.OwnedPurchasesReq
import com.huawei.hms.iap.entity.OwnedPurchasesResult
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceType
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.fillOSProperties
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.*
import java.util.*

class LicenseServiceImpl(
        private val msalWrapper: MSALWrapper,
        private val purchaseService: PurchaseService,
        private val selectMobileServiceType: SelectMobileServiceType
) : LicenseService {
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
            name = PREFS_NAME,
    )
    private val _licenseStatus = MutableStateFlow<LicenseStatusResponse?>(null)
    private val _status = MutableStateFlow(LicenseCheckState.Unknown)
    private var googleBillingClient: BillingClient? = null

    override val licenseStatus: StateFlow<LicenseStatusResponse?>
        get() = _licenseStatus.asStateFlow()

    override val status: StateFlow<LicenseCheckState>
        get() = _status.asStateFlow()

    override suspend fun refreshLicenceStatus(context: Context) {
        _status.emit(LicenseCheckState.SigningIn)
        var state = AuthState.Unknown
        if (!msalWrapper.initialize(context)) {
            state = msalWrapper.state.filter { it == AuthState.NeedToSignIn || it == AuthState.SignedIn || it == AuthState.Unknown }.first()
        }
        if (state == AuthState.SignedIn) {
            //Checking server license
            _status.emit(LicenseCheckState.GettingServerLicense)
            checkServerLicense(context)
            val license = loadLicense(context)
            if (license == null) {
                //Checking local purchases
                _status.emit(LicenseCheckState.GettingLocalLicense)
                val serviceType = selectMobileServiceType(SelectMobileServiceType.Case.Store).blockingGet()
                if (serviceType == MobileServiceType.Google) {
                    val purchase = createGoogleBilling(context).first()
                    //Notifying about purchase
                    if (purchase != null)
                        purchaseService.googlePurchase(msalWrapper.authHeader, purchase.orderId, purchase.isAutoRenewing, purchase.purchaseToken, purchase.signature, purchase.sku, purchase.purchaseTime, purchase.originalJson, purchase.purchaseState, purchase.developerPayload)
                } else if (serviceType == MobileServiceType.Huawei) {
                    val purchase = createHuaweiBilling(context).first()
                    //Notifying about purchase
                    if (purchase != null)
                        purchaseService.huaweiPurchase(msalWrapper.authHeader, purchase.first, purchase.second, purchase.third)
                }
                _status.emit(LicenseCheckState.RegettingServerLicense)
                checkServerLicense(context)
            }
            _status.emit(LicenseCheckState.Done)
            _licenseStatus.emit(loadLicense(context))
        } else {
            _status.emit(LicenseCheckState.Done)
            _licenseStatus.emit(null)
        }
    }

    private suspend fun checkServerLicense(context: Context) {
        val license = purchaseService.licenseStatus(msalWrapper.authHeader)
        context.dataStore.edit {
            it[longPreferencesKey(LICENSE_LAST_CHECK)] = Calendar.getInstance(Locale.getDefault()).timeInMillis
        }
        if (license.succeed) {
            saveLicense(context, license.data!!)
            if (license.data.isValid)
                context.dataStore.edit {
                    it[longPreferencesKey(LICENSE_LAST_POSITIVE_CHECK)] = Calendar.getInstance(Locale.getDefault()).timeInMillis
                }
        } else {
            saveLicense(context, null)
        }
    }

    private suspend fun saveLicense(context: Context, license: LicenseStatusResponse?) {
        context.dataStore.edit {
            if (license != null)
                it[stringPreferencesKey(LICENSE_STATUS)] = GsonBuilder().create().toJson(license)
            else
                it.remove(stringPreferencesKey(LICENSE_STATUS))
        }
    }

    private suspend fun loadLicense(context: Context): LicenseStatusResponse? =
            context.dataStore.data.map {
                val string = it[stringPreferencesKey(LICENSE_STATUS)] ?: ""
                if (string.isNotBlank())
                    GsonBuilder().create().fromJson(string, LicenseStatusResponse::class.java)
                else
                    null
            }.firstOrNull()

    private fun createGoogleBilling(context: Context): Flow<Purchase?> {
        return flow {
            destroyGoogleBillingClient()
            googleBillingClient = BillingClient.newBuilder(context)
                    .enablePendingPurchases()
                    .setListener { _, _ ->  }
                    .build()
            googleBillingClient?.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        var subscriptionPurchase: Purchase? = null
                        val purchasesResult = googleBillingClient!!.queryPurchases(BillingClient.SkuType.SUBS)
                        if (purchasesResult.responseCode == BillingClient.BillingResponseCode.OK && purchasesResult.purchasesList?.isNotEmpty() == true) {
                            for (p in purchasesResult.purchasesList!!) {
                                if (p.sku == SUBSCRIPTION_ID) {
                                    subscriptionPurchase = p
                                    break
                                }
                            }
                        }
                        if (subscriptionPurchase != null)
                            if (!subscriptionPurchase.isAcknowledged) {
                                val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(subscriptionPurchase.purchaseToken)
                                googleBillingClient?.acknowledgePurchase(acknowledgePurchaseParams.build()) { acknowledgeBillingResult ->
                                    if (acknowledgeBillingResult.responseCode == BillingClient.BillingResponseCode.OK)
                                        GlobalScope.launch {
                                            this@flow.emit(subscriptionPurchase)
                                        }
                                }
                            } else
                                GlobalScope.launch {
                                    this@flow.emit(subscriptionPurchase)
                                }
                    } else if (billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE) {
                        destroyGoogleBillingClient()
                        GlobalScope.launch {
                            this@flow.emit(null)
                        }
                    } else {
                        GlobalScope.launch {
                            this@flow.emit(null)
                        }
                        error("purchase error ${billingResult.debugMessage} (code=${billingResult.responseCode})")
                    }
                }

                override fun onBillingServiceDisconnected() {
                    destroyGoogleBillingClient()
                }
            })
        }
    }

    private fun destroyGoogleBillingClient() {
        googleBillingClient?.endConnection()
        googleBillingClient = null
    }

    private fun createHuaweiBilling(context: Context): Flow<Triple<String, String, Boolean>?> {
        return flow {
            Iap.getIapClient(context)
                    .isEnvReady
                    .addOnSuccessListener {
                        val req = OwnedPurchasesReq().apply {
                            priceType = IapClient.PriceType.IN_APP_SUBSCRIPTION
                        }
                        Iap.getIapClient(context).obtainOwnedPurchases(req)
                                .addOnSuccessListener { pr: OwnedPurchasesResult ->
                                    if (pr.status.isSuccess && pr.itemList.contains(SUBSCRIPTION_ID)) {
                                        val index = pr.itemList.indexOf(SUBSCRIPTION_ID)
                                        val iapData = InAppPurchaseData(pr.inAppPurchaseDataList[index])
                                        GlobalScope.launch {
                                            if (iapData.purchaseState == InAppPurchaseData.PurchaseState.PURCHASED)
                                                this@flow.emit(Triple(pr.inAppPurchaseDataList[index], pr.inAppSignature[index], iapData.price == 0L))
                                            else
                                                this@flow.emit(null)
                                        }
                                    }
                                }
                                .addOnFailureListener {
                                    error("Error getting current purchases")
                                    val properties = hashMapOf<String, String>().apply { fillOSProperties(context) }
                                    CrashesHelper.logError(it, "LicenseServiceImpl.getIapClient.obtainOwnedPurchases", properties)
                                    GlobalScope.launch {
                                        this@flow.emit(null)
                                    }
                                }
                    }
                    .addOnFailureListener { e ->
                        error("Cannot access AppGallery (${e.message})")
                        val properties = hashMapOf<String, String>().apply { fillOSProperties(context) }
                        CrashesHelper.logError(e, "LicenseServiceImpl.getIapClient.isEnvReady", properties)
                        GlobalScope.launch {
                            this@flow.emit(null)
                        }
                    }
        }
    }

    private fun error(message: String) {
        Log.e(TAG, message)
        //Snackbar.make(requireView(), message, Snackbar.LENGTH_LONG).show()
    }

    companion object {
        val TAG = LicenseService::class.simpleName!!
        val PREFS_NAME = LicenseService::class.simpleName!!
        const val SUBSCRIPTION_ID = "test_week_subscription"
        const val LICENSE_STATUS = "LicenseStatus"
        const val LICENSE_LAST_CHECK = "LicenseLastCheck"
        const val LICENSE_LAST_POSITIVE_CHECK = "LicenseLastPositiveCheck"
    }
}
