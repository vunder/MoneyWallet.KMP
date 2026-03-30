package ru.alexeystarchikov.moneywallet.synchronization.data.service

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.kizitonwose.calendar.core.minusDays
import dev.jordond.connectivity.Connectivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.DataResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseCheckState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PaymentService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.ServerLicenseService
import kotlin.time.Clock
import kotlin.time.Instant

class LicenseServiceImpl(
    private val authWrapper: AuthLayerWrapper,
    private val purchaseService: ServerLicenseService,
    private val preferenceAccessor: SynchronizationPreferenceAccessor,
    dataStoreFactory: DataStoreFactory,
    private val timeService: TimeService,
    private val connectivity: Connectivity,
    private val paymentService: PaymentService,
    private val crashLogger: CrashLogger
) : LicenseService {
    private val dataStore = dataStoreFactory.create(PREFS_NAME)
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

    override suspend fun init() =
        doRefreshLicenseStatus(false)

    override suspend fun refreshLicenceStatus() =
        doRefreshLicenseStatus(true)

    override suspend fun savedLicense(): LicenseStatusResponse? =
        loadLicense()

    override suspend fun resetSavedLicense() {
        saveLicense(null)
        _licenseStatus.emit(null)
    }

    private suspend fun doRefreshLicenseStatus(forceCheck: Boolean) {
        if (!connectivity.status().isConnected)
            return

        val preferences = dataStore.data.first()
        val lastCheck = preferences[longPreferencesKey(LICENSE_LAST_CHECK)]?.let {
            Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.currentSystemDefault())
        }

        val today = timeService.getLocalDate()
        val threeDaysAgo = today.minusDays(3).atTime(0, 0)
        val tenDaysAgo = today.minusDays(10).atTime(0, 0)

        val isSyncEnabled = preferenceAccessor.syncEnabledFlow.first()

        if ((isSyncEnabled || forceCheck) && loadLicense()?.isValid != true) {
            val lastPositiveCheck =
                preferences[longPreferencesKey(LICENSE_LAST_POSITIVE_CHECK)]?.let {
                    Instant.fromEpochMilliseconds(it)
                        .toLocalDateTime(TimeZone.currentSystemDefault())
                }
            if (lastPositiveCheck == null) {
                dataStore.edit {
                    it[longPreferencesKey(LICENSE_LAST_POSITIVE_CHECK)] =
                        Clock.System.now().toEpochMilliseconds()
                }
            } else {
                if (lastPositiveCheck < tenDaysAgo && (lastCheck != null && lastCheck > threeDaysAgo)) {
                    // If more than 10 days license is invalid and last time checked it recently - disabling sync
                    preferenceAccessor.setSyncEnabled(false)
                }
            }
        }

        var license = loadLicense()
        // Re-checking when force or have license that is Valid but date expired
        if (forceCheck
            || (isSyncEnabled
                    && (lastCheck == null
                    || lastCheck < threeDaysAgo
                    || (license != null && license.isValid && currentLocalDateTime() > license.expiresOn)))
        ) {
            setCurrentStatus(LicenseCheckState.SigningIn)
            val state: AuthState = if (!authWrapper.initialize()) {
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
                checkServerLicense()
                license = loadLicense()
                if (license == null) {
                    //Checking local purchases
                    setCurrentStatus(LicenseCheckState.GettingLocalLicense)
                    //Notifying about purchase
                    val purchase = paymentService.getExistingPurchase()
                    if (purchase != null)
                        purchaseService.purchase(authWrapper.authHeader, purchase)
                    setCurrentStatus(LicenseCheckState.RegettingServerLicense)
                    checkServerLicense()
                }
                setCurrentStatus(LicenseCheckState.Done)
            } else {
                setCurrentStatus(LicenseCheckState.Done)
            }
        } else {
            setCurrentStatus(LicenseCheckState.NothingToDo)
        }
        _licenseStatus.emit(loadLicense())
    }

    private suspend fun setCurrentStatus(value: LicenseCheckState) {
        _currentStatus = value
        _status.emit(_currentStatus)
    }

    private suspend fun checkServerLicense() {
        val licenseData = purchaseService.licenseStatus(authWrapper.authHeader)
        _licenseDataStatus.emit(licenseData)
        dataStore.edit {
            it[longPreferencesKey(LICENSE_LAST_CHECK)] = Clock.System.now().toEpochMilliseconds()
        }
        if (licenseData.succeed) {
            saveLicense(licenseData.data!!)
            if (licenseData.data.isValid)
                dataStore.edit {
                    it[longPreferencesKey(LICENSE_LAST_POSITIVE_CHECK)] =
                        Clock.System.now().toEpochMilliseconds()
                }
        } else if (licenseData.statusCode == "404" || licenseData.statusCode == "NotFound") {
            saveLicense(null)
        }
    }

    private suspend fun saveLicense(license: LicenseStatusResponse?) {
        dataStore.edit {
            if (license != null)
                it[stringPreferencesKey(LICENSE_STATUS)] = json.encodeToString(license)
            else
                it.remove(stringPreferencesKey(LICENSE_STATUS))
        }
    }

    private suspend fun loadLicense(): LicenseStatusResponse? {
        val preferences = dataStore.data.first()
        val string = if (preferences.contains(stringPreferencesKey(LICENSE_STATUS)))
            preferences[stringPreferencesKey(LICENSE_STATUS)] ?: ""
        else
            ""
        return if (string.isNotBlank())
            try {
                json.decodeFromString<LicenseStatusResponse?>(string)
            } catch (exception: Throwable) {
                crashLogger.logError(
                    exception,
                    "loadLicense.decode",
                    mutableMapOf("string" to string)
                )
                null
            }
        else
            null
    }

    companion object {
        private val PREFS_NAME = LicenseService::class.simpleName ?: ""
        const val LICENSE_STATUS = "LicenseStatus"
        const val LICENSE_LAST_CHECK = "LicenseLastCheck"
        const val LICENSE_LAST_POSITIVE_CHECK = "LicenseLastPositiveCheck"
    }
}
