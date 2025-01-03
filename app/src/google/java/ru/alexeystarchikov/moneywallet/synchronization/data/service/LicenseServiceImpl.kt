package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.synchronization.domain.SyncInfo
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.DataResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.GooglePurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseCheckState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import java.util.Calendar
import java.util.Locale

class LicenseServiceImpl(
    private val authWrapper: AuthLayerWrapper,
    private val purchaseService: PurchaseService,
    private val preferenceAccessor: SynchronizationPreferenceAccessor
) : LicenseService {
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
        name = PREFS_NAME,
    )
    private val _licenseStatus = MutableSharedFlow<LicenseStatusResponse?>(1)
    private val _licenseDataStatus = MutableSharedFlow<DataResponse<LicenseStatusResponse>>(1)
    private var _currentStatus = LicenseCheckState.Unknown
    private val _status = MutableSharedFlow<LicenseCheckState>(1)
    private var googleBillingClient: BillingClient? = null
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
    private val scope = CoroutineScope(Dispatchers.IO + Job())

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

    override suspend fun getGooglePurchase(
        context: Context,
        productId: String
    ): GooglePurchaseModel? {
        val googlePurchaseChannel =
            createGoogleBilling(context, productId, productId == SyncInfo.SUBSCRIPTION_ID)
        val purchase = googlePurchaseChannel.receive()
        googlePurchaseChannel.close()
        destroyGoogleBillingClient()

        return purchase
    }

    override suspend fun resetSavedLicense(context: Context) {
        saveLicense(context, null)
        _licenseStatus.emit(null)
    }

    private suspend fun doRefreshLicenseStatus(context: Context, forceCheck: Boolean) {
        if (!isNetworkEnabled(context))
            return

        val preferences = context.dataStore.data.first()
        val lastCheck = preferences[longPreferencesKey(LICENSE_LAST_CHECK)]

        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.add(Calendar.DATE, -3)
        val threeDaysAgo = calendar.timeInMillis

        calendar.add(Calendar.DATE, -7)
        val tenDaysAgo = calendar.timeInMillis

        val isSyncEnabled = preferenceAccessor.syncEnabledFlow.first()

        if ((isSyncEnabled || forceCheck) && loadLicense(context)?.isValid != true) {
            val lastPositiveCheck = preferences[longPreferencesKey(LICENSE_LAST_POSITIVE_CHECK)]
            if (lastPositiveCheck == null) {
                context.dataStore.edit {
                    it[longPreferencesKey(LICENSE_LAST_POSITIVE_CHECK)] =
                        Calendar.getInstance(Locale.getDefault()).timeInMillis
                }
            } else {
                if (lastPositiveCheck < tenDaysAgo && (lastCheck != null && lastCheck > threeDaysAgo)) {
                    // If more than 10 days license is invalid and last time checked it recently - disabling sync
                    preferenceAccessor.setSyncEnabled(false)
                }
            }
        }

        var license = loadLicense(context)
        // Re-checking when force or have license that is Valid but date expired
        if (forceCheck
            || (isSyncEnabled
                    && (lastCheck == null
                    || lastCheck < threeDaysAgo
                    || (license != null && license.isValid && currentLocalDateTime() > license.expiresOn)))) {
            setCurrentStatus(LicenseCheckState.SigningIn)
            val state: AuthState = if (!authWrapper.initialize(context)) {
                val stateChannel = Channel<AuthState>()
                scope.launch {
                    authWrapper.state
                        .filter { it.isDeterministic() }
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
                    val googlePurchaseChannel =
                        createGoogleBilling(context, SyncInfo.SUBSCRIPTION_ID, true)
                    val purchase = googlePurchaseChannel.receive()
                    googlePurchaseChannel.close()
                    destroyGoogleBillingClient()
                    //Notifying about purchase
                    if (purchase != null)
                        purchaseService.googlePurchase(
                            authWrapper.authHeader,
                            purchase
                        )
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
        val licenseData = purchaseService.licenseStatus(authWrapper.authHeader)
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
        val preferences = context.dataStore.data.first()
        val string = if (preferences.contains(stringPreferencesKey(LICENSE_STATUS)))
            preferences[stringPreferencesKey(LICENSE_STATUS)] ?: ""
        else
            ""
        return if (string.isNotBlank())
            try {
                json.decodeFromString<LicenseStatusResponse?>(string)
            } catch (exception: Throwable) {
                CrashesHelper.logError(exception, "loadLicense.decode", mutableMapOf("string" to string))
                null
            }
        else
            null
    }

    private fun createGoogleBilling(
        context: Context,
        productId: String,
        isSubscription: Boolean
    ): Channel<GooglePurchaseModel?> {
        val channel = Channel<GooglePurchaseModel?>()

        destroyGoogleBillingClient()
        googleBillingClient = BillingClient.newBuilder(context)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
            )
            .setListener { _, _ -> }
            .build()
        googleBillingClient?.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    var subscriptionPurchase: Purchase? = null
                    val queryParams = QueryPurchasesParams.newBuilder()
                        .setProductType(if (isSubscription) BillingClient.ProductType.SUBS else BillingClient.ProductType.INAPP)
                        .build()
                    googleBillingClient?.queryPurchasesAsync(queryParams) { purchasesResult, purchasesList ->
                        if (purchasesResult.responseCode == BillingClient.BillingResponseCode.OK && purchasesList.isNotEmpty()) {
                            for (p in purchasesList) {
                                if (p.products.contains(productId)) {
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
                                        scope.launch {
                                            channel.send(subscriptionPurchase?.toGooglePurchaseModel())
                                        }
                                }
                            } else
                                scope.launch {
                                    channel.send(subscriptionPurchase?.toGooglePurchaseModel())
                                }
                        } else {
                            scope.launch {
                                channel.send(null)
                            }
                        }
                    }
                } else if (billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE) {
                    destroyGoogleBillingClient()
                    scope.launch {
                        channel.send(null)
                    }
                } else {
                    scope.launch {
                        channel.send(null)
                    }
                    error("purchase error ${billingResult.debugMessage} (code=${billingResult.responseCode})")
                }
            }

            override fun onBillingServiceDisconnected() {
                destroyGoogleBillingClient()
                scope.launch {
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

    private fun error(message: String) {
        Log.e(TAG, message)
        GlobalBus.post(ShowSnackbarMessageEvent(message))
    }

    private fun isNetworkEnabled(context: Context): Boolean {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (connectivityManager != null) {
            val currentNetwork = connectivityManager.activeNetwork
            val caps = connectivityManager.getNetworkCapabilities(currentNetwork)
                ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && caps.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_VALIDATED
            )
        }
        return false
    }

    private fun Purchase.toGooglePurchaseModel() =
        GooglePurchaseModel(
            this.orderId!!,
            this.isAutoRenewing,
            this.purchaseToken,
            this.signature,
            this.products.first(),
            this.purchaseTime,
            this.originalJson,
            this.purchaseState,
            this.developerPayload,
            isFree = false
        )

    companion object {
        private val TAG = LicenseService::class.java.simpleName
        private val PREFS_NAME = LicenseService::class.java.simpleName
        const val LICENSE_STATUS = "LicenseStatus"
        const val LICENSE_LAST_CHECK = "LicenseLastCheck"
        const val LICENSE_LAST_POSITIVE_CHECK = "LicenseLastPositiveCheck"
    }
}
