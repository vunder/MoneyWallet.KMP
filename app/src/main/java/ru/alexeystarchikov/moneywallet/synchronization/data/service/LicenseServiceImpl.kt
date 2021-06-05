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
import com.huawei.hms.iap.Iap
import com.huawei.hms.iap.IapClient
import com.huawei.hms.iap.entity.InAppPurchaseData
import com.huawei.hms.iap.entity.OwnedPurchasesReq
import com.huawei.hms.iap.entity.OwnedPurchasesResult
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceType
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.fillOSProperties
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.SyncInfo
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
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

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

    override suspend fun getGooglePurchase(context: Context, productId: String): Purchase? {
        val googlePurchaseChannel =
            createGoogleBilling(context, productId, productId == SyncInfo.SUBSCRIPTION_ID)
        val purchase = googlePurchaseChannel.receive()
        googlePurchaseChannel.close()
        destroyGoogleBillingClient()

        return purchase
    }

    override suspend fun getHuaweiPurchase(
        context: Context,
        productId: String
    ): Pair<String, String>? {
        val huaweiPurchaseChannel =
            createHuaweiBilling(context, productId, productId == SyncInfo.HUAWEI_SUBSCRIPTION_ID)
        val purchase = huaweiPurchaseChannel.receive()
        huaweiPurchaseChannel.close()

        return if (purchase?.first.isNullOrBlank()) null else Pair(
            purchase!!.first,
            purchase.second
        )
    }

    override suspend fun resetSavedLicense(context: Context) =
        saveLicense(context, null)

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
                        lastPositiveCheckChannel.send(
                            it[longPreferencesKey(
                                LICENSE_LAST_POSITIVE_CHECK
                            )]
                        )
                        this.cancel()
                    }
            }
            val lastPositiveCheck = lastPositiveCheckChannel.receive()
            if (lastPositiveCheck == null) {
                context.dataStore.edit {
                    it[longPreferencesKey(LICENSE_LAST_POSITIVE_CHECK)] =
                        Calendar.getInstance(Locale.getDefault()).timeInMillis
                }
            } else {
                if (lastPositiveCheck < tenDaysAgo && (lastCheck != null && lastCheck > threeDaysAgo)) {
                    // If more than 10 days license is invalid and last time checked it recently - disabling sync
                    PreferencesHelper.setSyncEnabled(context, false)
                }
            }
        }

        var license = loadLicense(context)
        // Re-checking when force or have license that is Valid but date expired
        if (forceCheck || (PreferencesHelper.getSyncEnabled(context) && (lastCheck == null || lastCheck < threeDaysAgo || (license != null && license.isValid && Calendar.getInstance(
                Locale.getDefault()
            ).timeInMillis > license.expiresOn.time)))
        ) {
            setCurrentStatus(LicenseCheckState.SigningIn)
            val state: AuthState = if (!msalWrapper.initialize(context)) {
                val stateChannel = Channel<AuthState>()
                GlobalScope.launch {
                    msalWrapper.state
                        .filter { it == AuthState.NeedToSignIn || it == AuthState.SignedIn || it == AuthState.Unknown }
                        .collect {
                            stateChannel.send(it)
                            this.cancel()
                        }
                }
                stateChannel.receive()
            } else {
                AuthState.SignedIn
            }
            if (state == AuthState.SignedIn) {
                //Checking server license
                setCurrentStatus(LicenseCheckState.GettingServerLicense)
                checkServerLicense(context)
                license = loadLicense(context)
                if (license == null) {
                    //Checking local purchases
                    setCurrentStatus(LicenseCheckState.GettingLocalLicense)
                    val serviceType =
                        selectMobileServiceType(SelectMobileServiceType.Case.Store).blockingGet()
                    if (serviceType == MobileServiceType.Google) {
                        val googlePurchaseChannel =
                            createGoogleBilling(context, SyncInfo.SUBSCRIPTION_ID, true)
                        val purchase = googlePurchaseChannel.receive()
                        googlePurchaseChannel.close()
                        destroyGoogleBillingClient()
                        //Notifying about purchase
                        if (purchase != null)
                            purchaseService.googlePurchase(
                                msalWrapper.authHeader,
                                GooglePurchaseModel(
                                    purchase.orderId,
                                    purchase.isAutoRenewing,
                                    purchase.purchaseToken,
                                    purchase.signature,
                                    purchase.skus.first(),
                                    purchase.purchaseTime,
                                    purchase.originalJson,
                                    purchase.purchaseState,
                                    purchase.developerPayload,
                                    isFree = false
                                )
                            )
                    } else if (serviceType == MobileServiceType.Huawei) {
                        val huaweiPurchaseChannel =
                            createHuaweiBilling(context, SyncInfo.HUAWEI_SUBSCRIPTION_ID, true)
                        val purchase = huaweiPurchaseChannel.receive()
                        huaweiPurchaseChannel.close()
                        //Notifying about purchase
                        if (purchase != null)
                            purchaseService.huaweiPurchase(
                                msalWrapper.authHeader,
                                HuaweiPurchaseModel(purchase.first, purchase.second, purchase.third)
                            )
                    }
                    setCurrentStatus(LicenseCheckState.RegettingServerLicense)
                    checkServerLicense(context)
                }
                setCurrentStatus(LicenseCheckState.Done)
            } else {
                setCurrentStatus(LicenseCheckState.Done)
            }
        } else {
            setCurrentStatus(LicenseCheckState.NothingToDo)
        }
        _licenseStatus.emit(loadLicense(context))
    }

    private suspend fun setCurrentStatus(value: LicenseCheckState) {
        _currentStatus = value
        _status.emit(_currentStatus)
    }

    private suspend fun checkServerLicense(context: Context) {
        val licenseData = purchaseService.licenseStatus(msalWrapper.authHeader)
        _licenseDataStatus.emit(licenseData)
        context.dataStore.edit {
            it[longPreferencesKey(LICENSE_LAST_CHECK)] =
                Calendar.getInstance(Locale.getDefault()).timeInMillis
        }
        if (licenseData.succeed) {
            saveLicense(context, licenseData.data!!)
            if (licenseData.data.isValid)
                context.dataStore.edit {
                    it[longPreferencesKey(LICENSE_LAST_POSITIVE_CHECK)] =
                        Calendar.getInstance(Locale.getDefault()).timeInMillis
                }
        } else if (licenseData.statusCode == "404" || licenseData.statusCode == "NotFound") {
            saveLicense(context, null)
        }
    }

    private suspend fun saveLicense(context: Context, license: LicenseStatusResponse?) {
        context.dataStore.edit {
            if (license != null)
                it[stringPreferencesKey(LICENSE_STATUS)] = json.encodeToString(license)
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
                        try {
                            channel.send(json.decodeFromString(string))
                        } catch (exception: Exception) {
                            channel.send(null)
                        }
                    else
                        channel.send(null)
                    this.cancel()
                }
        }
        return channel.receive()
    }

    private suspend fun createGoogleBilling(
        context: Context,
        productId: String,
        isSubscription: Boolean
    ): Channel<Purchase?> {
        val channel = Channel<Purchase?>()

        destroyGoogleBillingClient()
        googleBillingClient = BillingClient.newBuilder(context)
            .enablePendingPurchases()
            .setListener { _, _ -> }
            .build()
        googleBillingClient?.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    var subscriptionPurchase: Purchase? = null
                    googleBillingClient!!.queryPurchasesAsync(if (isSubscription) BillingClient.SkuType.SUBS else BillingClient.SkuType.INAPP) { purchasesResult, purchasesList ->
                        if (purchasesResult.responseCode == BillingClient.BillingResponseCode.OK && purchasesList.isNotEmpty()) {
                            for (p in purchasesList) {
                                if (p.skus.contains(productId)) {
                                    subscriptionPurchase = p
                                    break
                                }
                            }
                        }
                        if (subscriptionPurchase != null) {
                            if (!subscriptionPurchase!!.isAcknowledged) {
                                val acknowledgePurchaseParams =
                                    AcknowledgePurchaseParams.newBuilder()
                                        .setPurchaseToken(subscriptionPurchase!!.purchaseToken)
                                googleBillingClient?.acknowledgePurchase(acknowledgePurchaseParams.build()) { acknowledgeBillingResult ->
                                    if (acknowledgeBillingResult.responseCode == BillingClient.BillingResponseCode.OK)
                                        GlobalScope.launch {
                                            channel.send(subscriptionPurchase)
                                        }
                                }
                            } else
                                GlobalScope.launch {
                                    channel.send(subscriptionPurchase)
                                }
                        } else {
                            GlobalScope.launch {
                                channel.send(null)
                            }
                        }
                    }
                } else if (billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE) {
                    destroyGoogleBillingClient()
                    GlobalScope.launch {
                        channel.send(null)
                    }
                } else {
                    GlobalScope.launch {
                        channel.send(null)
                    }
                    error("purchase error ${billingResult.debugMessage} (code=${billingResult.responseCode})")
                }
            }

            override fun onBillingServiceDisconnected() {
                destroyGoogleBillingClient()
                GlobalScope.launch {
                    channel.send(null)
                }
            }
        })

        return channel
    }

    private fun destroyGoogleBillingClient() {
        googleBillingClient?.endConnection()
        googleBillingClient = null
    }

    private fun createHuaweiBilling(
        context: Context,
        productId: String,
        isSubscription: Boolean
    ): Channel<Triple<String, String, Boolean>?> {
        val channel = Channel<Triple<String, String, Boolean>?>()
        Iap.getIapClient(context)
            .isEnvReady
            .addOnSuccessListener {
                val req = OwnedPurchasesReq().apply {
                    priceType =
                        if (isSubscription) IapClient.PriceType.IN_APP_SUBSCRIPTION else IapClient.PriceType.IN_APP_NONCONSUMABLE
                }
                Iap.getIapClient(context).obtainOwnedPurchases(req)
                    .addOnSuccessListener { pr: OwnedPurchasesResult ->
                        if (pr.status.isSuccess && pr.itemList.contains(productId)) {
                            val index = pr.itemList.indexOf(productId)
                            val iapData = InAppPurchaseData(pr.inAppPurchaseDataList[index])
                            GlobalScope.launch {
                                if (iapData.purchaseState == InAppPurchaseData.PurchaseState.PURCHASED)
                                    channel.send(
                                        Triple(
                                            pr.inAppPurchaseDataList[index],
                                            pr.inAppSignature[index],
                                            iapData.price == 0L || iapData.productId == PreferencesHelper.PRO_VERSION_HMS
                                        )
                                    )
                                else
                                    channel.send(null)
                            }
                        }
                    }
                    .addOnFailureListener {
                        error("Error getting current purchases")
                        val properties =
                            hashMapOf<String, String>().apply { fillOSProperties(context) }
                        CrashesHelper.logError(
                            it,
                            "LicenseServiceImpl.getIapClient.obtainOwnedPurchases",
                            properties
                        )
                        GlobalScope.launch {
                            channel.send(null)
                        }
                    }
            }
            .addOnFailureListener { e ->
                error("Cannot access AppGallery (${e.message})")
                val properties = hashMapOf<String, String>().apply { fillOSProperties(context) }
                CrashesHelper.logError(e, "LicenseServiceImpl.getIapClient.isEnvReady", properties)
                GlobalScope.launch {
                    channel.send(null)
                }
            }

        return channel
    }

    private fun error(message: String) {
        Log.e(TAG, message)
        //Snackbar.make(requireView(), message, Snackbar.LENGTH_LONG).show()
    }

    @Suppress("DEPRECATION")
    private fun isNetworkEnabled(context: Context): Boolean {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (connectivityManager != null) {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val currentNetwork = connectivityManager.activeNetwork
                val caps = connectivityManager.getNetworkCapabilities(currentNetwork)
                    ?: return false
                return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && caps.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_VALIDATED
                )
            }

            val activeNetwork = connectivityManager.activeNetworkInfo
            return activeNetwork != null && activeNetwork.isConnected
        }
        return false
    }

    companion object {
        private val TAG = LicenseService::class.java.simpleName
        private val PREFS_NAME = LicenseService::class.java.simpleName
        const val LICENSE_STATUS = "LicenseStatus"
        const val LICENSE_LAST_CHECK = "LicenseLastCheck"
        const val LICENSE_LAST_POSITIVE_CHECK = "LicenseLastPositiveCheck"
    }
}
