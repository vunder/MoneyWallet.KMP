package ru.alexeystarchikov.moneywallet.preferences.synchronization.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mimetis.dotmim.sync.SyncResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.getCurrentStore
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncLicenseStatus
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncStatus
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.Validity
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseCheckState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncAuthProvider

@OptIn(ExperimentalCoroutinesApi::class)
class SynchronizationPreferencesViewModel(
    appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val syncPreferenceAccessor: SynchronizationPreferenceAccessor,
    private val workDb: IWorkDatabase,
    private val authWrapper: AuthLayerWrapper,
    private val licenseService: LicenseService,
    private val syncStatusProvider: SynchronizationStatusProvider,
    private val appServices: AppServices,
    private val platform: Platform
) : ViewModel() {
    val latestStatusFlow = workDb.workDao.lastTaskWork(syncStatusProvider.workName)
        .filterNotNull()
        .flatMapLatest { work -> workDb.worklogDao.get(work.id).map { work to it } }
        .map { log ->
            val syncResultLog =
                log.second.firstOrNull { x -> x.name == "SyncResult.finish" }
            val syncResultString = syncResultLog?.value

            val summary: String
            val totalChanges = if (!syncResultString.isNullOrBlank()) {
                val syncResult =
                    Json.decodeFromString<SyncResult>(syncResultString)
                summary = syncResult.toString()
                (syncResult.changesAppliedOnClient?.totalAppliedChanges ?: 0) +
                        (syncResult.changesAppliedOnServer?.totalAppliedChanges
                            ?: 0)
            } else {
                summary = ""
                0
            }

            SyncStatus(
                log.first.startDate,
                log.first.status,
                totalChanges,
                summary
            )
        }

    val authProvider = syncPreferenceAccessor.authProviderFlow
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            SyncAuthProvider.Microsoft
        )

    fun setAuthProvider(value: SyncAuthProvider) = viewModelScope.launch(Dispatchers.IO) {
        syncPreferenceAccessor.setAuthProvider(value)
    }

    val syncEnabled = syncPreferenceAccessor.syncEnabledFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            false
        )

    fun setSyncEnabled(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        syncPreferenceAccessor.setSyncEnabled(value)
    }

    val autoSyncEnabled = syncPreferenceAccessor.autoSyncEnabledFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            false
        )

    fun setAutoSyncEnabled(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        syncPreferenceAccessor.setAutoSyncEnabled(value)
    }

    val autoSyncPeriod = syncPreferenceAccessor.autoSyncPeriodFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            SyncPeriod.Hour
        )

    fun setAutoSyncPeriod(value: SyncPeriod) = viewModelScope.launch(Dispatchers.IO) {
        syncPreferenceAccessor.setAutoSyncPeriod(value)
    }

    val autoSyncWifiOnly = syncPreferenceAccessor.autoSyncWifiOnlyFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            false
        )

    fun setAutoSyncWifiOnly(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        syncPreferenceAccessor.setAutoSyncWifiOnly(value)
    }

    val showResults = syncPreferenceAccessor.syncShowResultsFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            true
        )

    fun setShowResults(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        syncPreferenceAccessor.setSyncShowResults(value)
    }

    val showSyncNotificationsWithResultsOnly =
        syncPreferenceAccessor.showSyncNotificationsWithResultsOnlyFlow
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                false
            )

    fun setShowSyncNotificationsWithResultsOnly(value: Boolean) =
        viewModelScope.launch(Dispatchers.IO) {
            syncPreferenceAccessor.setShowSyncNotificationsWithResultsOnly(value)
        }

    val extendedPreferences = appPreferenceAccessor.extendedPreferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val authHeader get() = authWrapper.authHeader
    val userId get() = authWrapper.userId

    fun refreshLicenseStatus() = viewModelScope.launch(Dispatchers.IO + SupervisorJob()) {
        licenseService.refreshLicenceStatus()
    }

    val signingInFlow = authWrapper.state.map {
        it in AuthState.GettingApp..AuthState.GettingTokenSilently
    }

    val signedInFlow = authWrapper.state.map {
        it == AuthState.SignedIn
    }

    val canGetLicense = licenseService.status.map {
        it == LicenseCheckState.Unknown || it == LicenseCheckState.Done
    }

    val licenseStatus = licenseService.licenseStatus
        .map {
            when {
                it == null -> SyncLicenseStatus.NoData
                it.isValid && it.isFree -> SyncLicenseStatus.FreeSubscription(
                    it.expiresOn,
                    it.purchaseStore.name
                )

                it.isValid && !it.isFree -> SyncLicenseStatus.Subscription(
                    it.expiresOn,
                    it.purchaseStore.name
                )

                it.validity == Validity.NotChecked -> SyncLicenseStatus.InvalidNotApproved
                currentLocalDateTime() > it.expiresOn -> SyncLicenseStatus.InvalidExpired
                !it.isActive -> SyncLicenseStatus.InvalidInactive
                else -> SyncLicenseStatus.Invalid
            }
        }

    fun signIn() = viewModelScope.launch(Dispatchers.Default + SupervisorJob()) {
        authWrapper.initialize(true)
    }

    fun signOut() = viewModelScope.launch(Dispatchers.IO) {
        licenseService.resetSavedLicense()
        authWrapper.signOut().first()
    }

    suspend fun resetLicense() = licenseService.resetSavedLicense()

    suspend fun showShowDataProcessingDialog(): Boolean =
        syncPreferenceAccessor.everShowedDataProcessing.first()

    fun triggerEverShowerDataProcessing() = viewModelScope.launch(Dispatchers.IO) {
        syncPreferenceAccessor.setEverShowedDataProcessing(true)
    }

    fun emailToSupport() = viewModelScope.launch(Dispatchers.IO) {
        appServices.launchEmail(
            receiver = "support@money-wallet.net",
            subject = "#MoneyWallet ${BuildKonfig.VERSION_NAME} sync license support request",
            body = getSupportEmailText()
        )
    }

    private suspend fun getSupportEmailText(): String = licenseService.licenseStatus.map {
        val detailsBuilder = StringBuilder(700)
            .appendLine("DO NOT DELETE FOLLOWING DATA!!!").appendLine()
            .appendLine("License validity is ${it?.validity} (id is ${it?.id})")
            .append("UserId=").appendLine(authWrapper.userId)
            .append("App ").append(BuildKonfig.VERSION_NAME).append(" Code ")
            .appendLine(BuildKonfig.VERSION_CODE)
            .appendLine(platform.name)
            .apply { if (platform.deviceName.isNotBlank()) appendLine(platform.deviceName) }
            .append("Flavor=").appendLine(getCurrentStore())
            .appendLine("DB_VERSION=$DB_VERSION")
            .append("Country=").appendLine(platform.country)
            .append("Language=").appendLine(platform.language)
        detailsBuilder
            .appendLine()
            .appendLine("Describe your problem...")

        detailsBuilder.toString()
    }.first()

    val syncInProgress = syncStatusProvider.syncInProgress
    val syncRunStatus = syncStatusProvider.syncRunStatus

    fun launchSync(): Boolean {
        if (syncStatusProvider.isRunning)
            return false

        syncStatusProvider.manualLaunch(authWrapper.userId, authWrapper.authHeader)
        return true
    }

    init {
        viewModelScope.launch {
            combine(
                syncPreferenceAccessor.syncEnabledFlow,
                syncPreferenceAccessor.autoSyncEnabledFlow,
                syncPreferenceAccessor.autoSyncPeriodFlow,
                syncPreferenceAccessor.autoSyncWifiOnlyFlow
            ) { enabled, autoSync, period, wifiOnly ->
                if (enabled && autoSync) {
                    syncStatusProvider.runPeriodically(period.toHours(), wifiOnly)
                } else {
                    syncStatusProvider.cancelPeriodical()
                }
            }.collect {}
        }
    }
}
