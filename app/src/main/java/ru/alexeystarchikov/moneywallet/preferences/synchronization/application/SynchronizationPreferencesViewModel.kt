package ru.alexeystarchikov.moneywallet.preferences.synchronization.application

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mimetis.dotmim.sync.SyncResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.preferences.purchaseProVersion
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncLicenseStatus
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncStatus
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SynchronizationWorkerConfigurator
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.Validity
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseCheckState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject
import javax.inject.Named
import kotlin.math.pow

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SynchronizationPreferencesViewModel @Inject constructor(
    private val preferenceAccessor: PreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val workDb: WorkDatabase,
    @Named("GenericSync")
    private val authWrapper: AuthLayerWrapper,
    private val licenseService: LicenseService,
    private val purchaseService: PurchaseService,
    private val syncWorkerConfigurator: SynchronizationWorkerConfigurator
) : ViewModel() {
    val latestStatusFlow = workDb.workDao.lastTaskWork(SynchronizationWorker::class.java.name)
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

    val authProvider
        get() = preferenceAccessor.authProviderFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.authProvider
            )

    fun setAuthProvider(value: AuthProvider) {
        preferenceAccessor.authProvider = value
    }

    val syncEnabled
        get() = preferenceAccessor.syncEnabledFlow
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                preferenceAccessor.syncEnabled
            )

    fun setSyncEnabled(value: Boolean) {
        preferenceAccessor.syncEnabled = value
    }

    val autoSyncEnabled
        get() = preferenceAccessor.autoSyncEnabledFlow
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                preferenceAccessor.autoSyncEnabled
            )

    fun setAutoSyncEnabled(value: Boolean) {
        preferenceAccessor.autoSyncEnabled = value
    }

    val autoSyncPeriod
        get() = preferenceAccessor.autoSyncPeriodFlow
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                preferenceAccessor.autoSyncPeriod
            )

    fun setAutoSyncPeriod(value: SyncPeriod) {
        preferenceAccessor.autoSyncPeriod = value
    }

    val autoSyncWifiOnly
        get() = preferenceAccessor.autoSyncWifiOnlyFlow
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                preferenceAccessor.autoSyncWifiOnly
            )

    fun setAutoSyncWifiOnly(value: Boolean) {
        preferenceAccessor.autoSyncWifiOnly = value
    }

    val showResults
        get() = preferenceAccessor.syncShowResultsFlow
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                preferenceAccessor.syncShowResults
            )

    fun setShowResults(value: Boolean) {
        preferenceAccessor.syncShowResults = value
    }

    val showSyncNotificationsWithResultsOnly
        get() = preferenceAccessor.showSyncNotificationsWithResultsOnlyFlow
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                preferenceAccessor.showSyncNotificationsWithResultsOnly
            )

    fun setShowSyncNotificationsWithResultsOnly(value: Boolean) {
        preferenceAccessor.showSyncNotificationsWithResultsOnly = value
    }

    val extendedPreferences
        get() = appPreferenceAccessor.extendedPreferencesFlow
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                appPreferenceAccessor.extendedPreferences
            )

    val authHeader get() = authWrapper.authHeader
    val userId get() = authWrapper.userId

    suspend fun refreshLicenseStatus(context: Context) =
        licenseService.refreshLicenceStatus(context)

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
                Calendar.getInstance(Locale.getDefault()).timeInMillis > it.expiresOn.time -> SyncLicenseStatus.InvalidExpired
                !it.isActive -> SyncLicenseStatus.InvalidInactive
                else -> SyncLicenseStatus.Invalid
            }
        }

    val supportEmailText = licenseService.licenseStatus.map {
        val detailsBuilder = StringBuilder(700)
            .appendLine("DO NOT DELETE FOLLOWING DATA!!!").appendLine()
            .appendLine("License validity is ${it?.validity} (id is ${it?.id})")
            .append("UserId=").appendLine(authWrapper.userId)
            .append("App ").appendLine(BuildConfig.VERSION_NAME)
            .append("Android ").append(Build.VERSION.RELEASE).append(" SDK")
            .appendLine(Build.VERSION.SDK_INT)
            .appendLine("${Build.MANUFACTURER}, ${Build.MODEL} Platform ${BuildConfig.FLAVOR} ")
            .append("Flavor=").appendLine(BuildConfig.FLAVOR)
            .appendLine(if (preferenceAccessor.isProVersion) "Pro" else "(NoPro)")
            .appendLine("DB_VERSION=$DB_VERSION")
//                    database.openHelper.readableDatabase.query("SELECT Date, VersionMajor, VersionMinor, AndroidVersion  FROM Version ORDER BY VersionMajor DESC, VersionMinor DESC, AndroidVersion DESC").use {cursor ->
//                        if (cursor.moveToNext()) {
//                            detailsBuilder
//                                .append("Last DB update: ")
//                                .append("Date=").append(cursor.getString(0)).append(", ")
//                                .append("VersionMajor=").append(cursor.getInt(1)).append(", ")
//                                .append("VersionMinor=").append(cursor.getInt(2)).append(", ")
//                                .append("AndroidVersion=").appendLine(cursor.getInt(3))
//                        }
//                    }
        detailsBuilder
            .appendLine()
            .appendLine("Describe your problem...")

        detailsBuilder.toString()
    }

    fun signIn(activity: Activity) = authWrapper.initialize(activity, true)

    suspend fun signOut(context: Context): Boolean {
        licenseService.resetSavedLicense(context)
        return authWrapper.signOut().first()
    }

    suspend fun resetLicense(context: Context) = licenseService.resetSavedLicense(context)

    val isProVersion get() = preferenceAccessor.isProVersion

    fun getLicenseViaProVersion(context: Context) {
        viewModelScope.launch {
            purchaseProVersion(
                context,
                licenseService,
                purchaseService,
                authWrapper
            )
            // Update license
            refreshLicenseStatus(context)
        }
    }

    init {
        viewModelScope.launch {
            combine(
                preferenceAccessor.syncEnabledFlow,
                preferenceAccessor.autoSyncEnabledFlow,
                preferenceAccessor.autoSyncPeriodFlow,
                preferenceAccessor.autoSyncWifiOnlyFlow
            ) { enabled, autoSync, period, wifiOnly ->
                if (enabled && autoSync) {
                    syncWorkerConfigurator.runPeriodically(2.0.pow(period.value), wifiOnly)
                } else {
                    syncWorkerConfigurator.cancelPeriodical()
                }
            }.collect {}
        }
    }
}
