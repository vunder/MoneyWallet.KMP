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
import com.huawei.hms.iap.Iap
import com.huawei.hms.iap.IapClient
import com.huawei.hms.iap.entity.InAppPurchaseData
import com.huawei.hms.iap.entity.OwnedPurchasesReq
import com.huawei.hms.iap.entity.OwnedPurchasesResult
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
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.fillOSProperties
import ru.alexeystarchikov.moneywallet.synchronization.domain.SyncInfo
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.DataResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.HuaweiPurchaseModel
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
        if (forceCheck || (preferenceAccessor.syncEnabledFlow.first() && (lastCheck == null || lastCheck < threeDaysAgo || (license != null && license.isValid && Calendar.getInstance(
                Locale.getDefault()
            ).timeInMillis > license.expiresOn.time)))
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
                    val huaweiPurchaseChannel =
                        createHuaweiBilling(context, SyncInfo.HUAWEI_SUBSCRIPTION_ID, true)
                    val purchase = huaweiPurchaseChannel.receive()
                    huaweiPurchaseChannel.close()
                    //Notifying about purchase
                    if (purchase != null)
                        purchaseService.huaweiPurchase(
                            authWrapper.authHeader,
                            HuaweiPurchaseModel(purchase.first, purchase.second, purchase.third)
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
                            scope.launch {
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
                        scope.launch {
                            channel.send(null)
                        }
                    }
            }
            .addOnFailureListener { e ->
                error("Cannot access AppGallery (${e.message})")
                val properties = hashMapOf<String, String>().apply { fillOSProperties(context) }
                CrashesHelper.logError(e, "LicenseServiceImpl.getIapClient.isEnvReady", properties)
                scope.launch {
                    channel.send(null)
                }
            }

        return channel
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

    companion object {
        private val TAG = LicenseService::class.java.simpleName
        private val PREFS_NAME = LicenseService::class.java.simpleName
        const val LICENSE_STATUS = "LicenseStatus"
        const val LICENSE_LAST_CHECK = "LicenseLastCheck"
        const val LICENSE_LAST_POSITIVE_CHECK = "LicenseLastPositiveCheck"
    }
}
