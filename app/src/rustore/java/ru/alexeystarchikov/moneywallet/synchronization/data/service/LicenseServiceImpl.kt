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
import ru.alexeystarchikov.moneywallet.helpers.PaymentLogger
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.synchronization.domain.SyncInfo
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.DataResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.RuStorePurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseCheckState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import ru.rustore.sdk.billingclient.RuStoreBillingClient
import ru.rustore.sdk.billingclient.RuStoreBillingClientFactory
import ru.rustore.sdk.billingclient.model.purchase.Purchase
import ru.rustore.sdk.billingclient.model.purchase.PurchaseState
import ru.rustore.sdk.billingclient.utils.resolveForBilling
import ru.rustore.sdk.core.exception.RuStoreException
import ru.rustore.sdk.core.exception.RuStoreNotInstalledException
import ru.rustore.sdk.core.exception.RuStoreUserUnauthorizedException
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
    private var _client: RuStoreBillingClient? = null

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

    override suspend fun getRuStorePurchase(
        context: Context,
        productId: String
    ): RuStorePurchaseModel? {
        val channel = Channel<RuStorePurchaseModel?>()
        _client = RuStoreBillingClientFactory.create(
            context,
            "278490047",
            "mwapp",
            externalPaymentLoggerFactory = { tag -> PaymentLogger("${tag}_LicenseServiceImpl") },
            debugLogs = true
        )
        _client?.purchases?.getPurchases()
            ?.addOnSuccessListener { purchases: List<Purchase> ->
                if (purchases.isNotEmpty()) {
                    val purchase = purchases
                        .sortedByDescending { it.purchaseTime }
                        .firstOrNull { it.productId == productId }
                    // CONFIRMED state is necessary for non-consumable purchases
                    val purchaseResult =
                        if (purchase?.purchaseState == PurchaseState.CONFIRMED || purchase?.purchaseState == PurchaseState.PAID)
                            purchase.toRuStorePurchaseModel()
                        else
                            null
                    CoroutineScope(Dispatchers.IO).launch {
                        channel.send(purchaseResult)
                    }
                } else {
                    CoroutineScope(Dispatchers.IO).launch {
                        channel.send(null)
                    }
                }
                _client = null
            }
            ?.addOnFailureListener { throwable: Throwable ->
                if (throwable is RuStoreNotInstalledException) {
                    error("RuStore is not installed")
                } else if (throwable is RuStoreUserUnauthorizedException) {
                    error("RuStore User Not Authorized")
                } else {
                    CrashesHelper.logError(
                        throwable,
                        "LicenseServiceImpl.createRuStoreBilling RuStoreBillingClient.purchases.getPurchases"
                    )
                    error("Exception while getting RuStore purchases")
                    if (throwable is RuStoreException)
                        throwable.resolveForBilling(context)
                }
                CoroutineScope(Dispatchers.IO).launch {
                    channel.send(null)
                }
                _client = null
            }

        return channel.receive()
    }

    override suspend fun resetSavedLicense(context: Context) =
        saveLicense(context, null)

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

        if ((preferenceAccessor.syncEnabledFlow.first() || forceCheck) && loadLicense(context)?.isValid != true) {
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
        if (forceCheck || (preferenceAccessor.syncEnabledFlow.first() && (lastCheck == null || lastCheck < threeDaysAgo || (license != null && license.isValid && currentLocalDateTime() > license.expiresOn)))
        ) {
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
                    val purchase = getRuStorePurchase(context, SyncInfo.SUBSCRIPTION_ID)
                    //Notifying about purchase
                    if (purchase != null)
                        purchaseService.rustorePurchase(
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
                json.decodeFromString(string)
            } catch (exception: Exception) {
                null
            }
        else
            null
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

    private fun Purchase.toRuStorePurchaseModel() =
        RuStorePurchaseModel(
            this.purchaseId ?: "",
            this.purchaseTime?.time ?: 0,
            this.orderId ?: "",
            this.invoiceId ?: "",
            this.amount?.let { it / 100.0 } ?: -1.0,
            this.currency ?: "",
            this.quantity ?: 0,
            this.developerPayload,
            isFree = this.productId == PreferencesHelper.PRO_VERSION,
            subscriptionToken = this.subscriptionToken
        )

    companion object {
        private val TAG = LicenseService::class.java.simpleName
        private val PREFS_NAME = LicenseService::class.java.simpleName
        const val LICENSE_STATUS = "LicenseStatus"
        const val LICENSE_LAST_CHECK = "LicenseLastCheck"
        const val LICENSE_LAST_POSITIVE_CHECK = "LicenseLastPositiveCheck"
    }
}
