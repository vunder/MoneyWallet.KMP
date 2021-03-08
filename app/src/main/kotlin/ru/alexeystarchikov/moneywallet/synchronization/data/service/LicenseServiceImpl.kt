package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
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
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceType
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.fillOSProperties
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.DataResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.GooglePurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.HuaweiPurchaseModel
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
    private val _licenseStatus = MutableSharedFlow<LicenseStatusResponse?>()
    private val _licenseDataStatus = MutableSharedFlow<DataResponse<LicenseStatusResponse>>()
    private var _currentStatus = LicenseCheckState.Unknown
    private val _status = MutableSharedFlow<LicenseCheckState>()
    private var googleBillingClient: BillingClient? = null

    override val licenseStatus: SharedFlow<LicenseStatusResponse?>
        get() = _licenseStatus.asSharedFlow()

    override val licenseDataStatus: SharedFlow<DataResponse<LicenseStatusResponse>>
        get() = _licenseDataStatus.asSharedFlow()

    override val status: SharedFlow<LicenseCheckState>
        get() = _status.asSharedFlow()

    override val currentStatus: LicenseCheckState
        get() = _currentStatus

    override suspend fun init(context: Context) =
            doRefreshLicenseStatus(context, false)

    override suspend fun refreshLicenceStatus(context: Context) =
            doRefreshLicenseStatus(context, true)

    override suspend fun savedLicense(context: Context): LicenseStatusResponse? =
            loadLicense(context)

    private suspend fun doRefreshLicenseStatus(context: Context, forceCheck: Boolean) {
        if (!isNetworkEnabled(context))
            return

        val lastCheckChannel = Channel<Long?>()
        GlobalScope.launch {
            context.dataStore.data
                    .collect {
                        lastCheckChannel.send(it[longPreferencesKey(LICENSE_LAST_CHECK)])
                        this.cancel()
                    }
        }
        val lastCheck = lastCheckChannel.receive()

        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.add(Calendar.DATE, -3)
        val threeDaysAgo = calendar.timeInMillis

        calendar.add(Calendar.DATE, -7)
        val tenDaysAgo = calendar.timeInMillis

        if ((PreferencesHelper.getSyncEnabled(context) || forceCheck) && loadLicense(context)?.isValid != true) {
            val lastPositiveCheckChannel = Channel<Long?>()
            GlobalScope.launch {
                context.dataStore.data
                        .collect {
                            lastPositiveCheckChannel.send(it[longPreferencesKey(LICENSE_LAST_POSITIVE_CHECK)])
                            this.cancel()
                        }
            }
            val lastPositiveCheck = lastPositiveCheckChannel.receive()
            if (lastPositiveCheck == null) {
                context.dataStore.edit {
                    it[longPreferencesKey(LICENSE_LAST_POSITIVE_CHECK)] = Calendar.getInstance(Locale.getDefault()).timeInMillis
                }
            } else {
                if (lastPositiveCheck < tenDaysAgo && (lastCheck != null && lastCheck > threeDaysAgo)) {
                    // If more than 10 days license is invalid and last time checked it recently - disabling sync
                    PreferencesHelper.setSyncEnabled(context, false)
                }
            }
        }

        if (forceCheck || (PreferencesHelper.getSyncEnabled(context) && (lastCheck == null || lastCheck < threeDaysAgo))) {
            setCurrentStatus(LicenseCheckState.SigningIn)
            var state = AuthState.Unknown
            if (!msalWrapper.initialize(context)) {
                val stateChannel = Channel<AuthState>()
                GlobalScope.launch {
                    msalWrapper.state
                            .filter { it == AuthState.NeedToSignIn || it == AuthState.SignedIn || it == AuthState.Unknown }
                            .collect {
                                stateChannel.send(it)
                                this.cancel()
                            }
                }
                state = stateChannel.receive()
            }
            if (state == AuthState.SignedIn) {
                //Checking server license
                setCurrentStatus(LicenseCheckState.GettingServerLicense)
                checkServerLicense(context)
                val license = loadLicense(context)
                if (license == null) {
                    //Checking local purchases
                    setCurrentStatus(LicenseCheckState.GettingLocalLicense)
                    val serviceType = selectMobileServiceType(SelectMobileServiceType.Case.Store).blockingGet()
                    if (serviceType == MobileServiceType.Google) {
                        val googlePurchaseChannel = Channel<Purchase?>()
                        GlobalScope.launch {
                            createGoogleBilling(context).collect {
                                googlePurchaseChannel.send(it)
                                this.cancel()
                            }
                        }
                        val purchase = googlePurchaseChannel.receive()
                        //Notifying about purchase
                        if (purchase != null && purchase.orderId.isNotBlank())
                            purchaseService.googlePurchase(
                                    msalWrapper.authHeader,
                                    GooglePurchaseModel(purchase.orderId, purchase.isAutoRenewing, purchase.purchaseToken, purchase.signature, purchase.sku, purchase.purchaseTime, purchase.originalJson, purchase.purchaseState, purchase.developerPayload)
                            )
                    } else if (serviceType == MobileServiceType.Huawei) {
                        val huaweiPurchaseChannel = Channel<Triple<String, String, Boolean>?>()
                        GlobalScope.launch {
                            createHuaweiBilling(context).collect {
                                huaweiPurchaseChannel.send(it)
                                this.cancel()
                            }
                        }
                        val purchase = huaweiPurchaseChannel.receive()
                        //Notifying about purchase
                        if (purchase != null)
                            purchaseService.huaweiPurchase(msalWrapper.authHeader, HuaweiPurchaseModel(purchase.first, purchase.second, purchase.third))
                    }
                    setCurrentStatus(LicenseCheckState.RegettingServerLicense)
                    checkServerLicense(context)
                }
                setCurrentStatus(LicenseCheckState.Done)
                _licenseStatus.emit(loadLicense(context))
            } else {
                setCurrentStatus(LicenseCheckState.Done)
                _licenseStatus.emit(null)
            }
        } else {
            setCurrentStatus(LicenseCheckState.NothingToDo)
            _licenseStatus.emit(null)
        }
    }

    private suspend fun setCurrentStatus(value: LicenseCheckState) {
        _currentStatus = value
        _status.emit(_currentStatus)
    }

    private suspend fun checkServerLicense(context: Context) {
        val licenseData = purchaseService.licenseStatus(msalWrapper.authHeader)
        _licenseDataStatus.emit(licenseData)
        context.dataStore.edit {
            it[longPreferencesKey(LICENSE_LAST_CHECK)] = Calendar.getInstance(Locale.getDefault()).timeInMillis
        }
        if (licenseData.succeed) {
            saveLicense(context, licenseData.data!!)
            if (licenseData.data.isValid)
                context.dataStore.edit {
                    it[longPreferencesKey(LICENSE_LAST_POSITIVE_CHECK)] = Calendar.getInstance(Locale.getDefault()).timeInMillis
                }
        } else if (licenseData.statusCode == "404" || licenseData.statusCode == "NotFound") {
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

    private suspend fun loadLicense(context: Context): LicenseStatusResponse? {
        val channel = Channel<LicenseStatusResponse?>()
        GlobalScope.launch {
            context.dataStore.data
                    .collect {
                        val string = if (it.contains(stringPreferencesKey(LICENSE_STATUS)))
                            it[stringPreferencesKey(LICENSE_STATUS)] ?: ""
                        else
                            ""
                        if (string.isNotBlank())
                            channel.send(GsonBuilder().create().fromJson(string, LicenseStatusResponse::class.java))
                        else
                            channel.send(null)
                        this.cancel()
                    }
        }
        return channel.receive()
    }

    private suspend fun createGoogleBilling(context: Context): Flow<Purchase?> {
        return flow {
            val emptyResult = Purchase("{}", "")
            destroyGoogleBillingClient()
            googleBillingClient = BillingClient.newBuilder(context)
                    .enablePendingPurchases()
                    .setListener { _, _ -> }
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
                        if (subscriptionPurchase != null) {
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
                        } else {
                            GlobalScope.launch {
                                this@flow.emit(emptyResult)
                            }
                        }
                    } else if (billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE) {
                        destroyGoogleBillingClient()
                        GlobalScope.launch {
                            this@flow.emit(emptyResult)
                        }
                    } else {
                        GlobalScope.launch {
                            this@flow.emit(emptyResult)
                        }
                        error("purchase error ${billingResult.debugMessage} (code=${billingResult.responseCode})")
                    }
                }

                override fun onBillingServiceDisconnected() {
                    destroyGoogleBillingClient()
                    GlobalScope.launch {
                        this@flow.emit(emptyResult)
                    }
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

    @Suppress("DEPRECATION")
    private fun isNetworkEnabled(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (connectivityManager != null) {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val currentNetwork = connectivityManager.activeNetwork
                val caps = connectivityManager.getNetworkCapabilities(currentNetwork)
                        ?: return false
                return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }

            val activeNetwork = connectivityManager.activeNetworkInfo
            return activeNetwork != null && activeNetwork.isConnected
        }
        return false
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
