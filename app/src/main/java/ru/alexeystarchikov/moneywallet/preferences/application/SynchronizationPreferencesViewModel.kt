package ru.alexeystarchikov.moneywallet.preferences.application

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import com.mimetis.dotmim.sync.SyncResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.preferences.domain.SyncLicenseStatus
import ru.alexeystarchikov.moneywallet.preferences.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.preferences.domain.SyncStatus
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.DataResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseCheckState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import javax.inject.Inject
import javax.inject.Named

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SynchronizationPreferencesViewModel @Inject constructor(
    private val preferenceAccessor: PreferenceAccessor,
    private val workDb: WorkDatabase,
    @Named("GenericSync")
    private val authWrapper: AuthLayerWrapper,
    private val licenseService: LicenseService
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
        get() = preferenceAccessor.extendedPreferencesFlow
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                preferenceAccessor.extendedPreferences
            )

    val authHeader get() = authWrapper.authHeader
    val userId get() = authWrapper.userId

    fun initialize(context: Context) = authWrapper.initialize(context)

    val licenseStatus = flow {
        authWrapper.state.onEach { this.emit(it) }.collect()
        licenseService.status.onEach { this.emit(it) }.collect()
        licenseService.licenseDataStatus.onEach { this.emit(it) }.collect()
        licenseService.licenseStatus.filterNotNull().onEach { this.emit(it) }.collect()
    }.map {
        if (it is AuthState)
            when (it) {
                AuthState.WaitingToStart, AuthState.NeedToSignIn -> SyncLicenseStatus.NotSignedIn
                in AuthState.GettingApp..AuthState.GettingTokenSilently -> SyncLicenseStatus.SigningIn
                AuthState.SigningOut -> SyncLicenseStatus.SigningOut
                AuthState.SignedOut -> SyncLicenseStatus.SignedOut
                AuthState.SignedIn -> SyncLicenseStatus.SignedIn
                else -> SyncLicenseStatus.NotSignedIn
            }
        else if (it is LicenseCheckState && it in LicenseCheckState.GettingServerLicense..LicenseCheckState.RegettingServerLicense)
            SyncLicenseStatus.GettingLicense
        else if (it is DataResponse<*> && !it.succeed && it.statusCode == "401")
            SyncLicenseStatus.Unauthorized
        else if (it is LicenseStatusResponse)
            if (it.isValid)
                SyncLicenseStatus.HasLicense
            else
                SyncLicenseStatus.NoLicense
        else
            SyncLicenseStatus.NotSignedIn
    }.distinctUntilChanged()

    val syncStatus = licenseService.status.map {
        return@map when (it) {
            in LicenseCheckState.GettingServerLicense..LicenseCheckState.RegettingServerLicense ->
                SyncLicenseStatus.GettingLicense

            LicenseCheckState.Done ->
                SyncLicenseStatus.HasLicense

            LicenseCheckState.NothingToDo ->
                SyncLicenseStatus.Unauthorized

            else ->
                SyncLicenseStatus.NoLicense
        }
    }

//    private val _licenseStatus = MutableStateFlow(SyncLicenseStatus(false, null))
//    val licenseStatus = _licenseStatus.asStateFlow()

    fun licenseStatusClick(activity: Activity) {
//        if ((preference.summary ?: "").contains("401")) {
//            viewModelScope.launch {
//                authWrapper.signOut().filter { it }
//                    .collect { authWrapper.initialize(activity, true) }
//            }
//        } else {
//            viewModelScope.launch {
//                licenseService.refreshLicenceStatus(activity)
//            }
//        }
    }
}
