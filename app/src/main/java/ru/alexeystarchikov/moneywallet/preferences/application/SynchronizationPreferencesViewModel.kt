package ru.alexeystarchikov.moneywallet.preferences.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mimetis.dotmim.sync.SyncResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.preferences.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.preferences.domain.SyncStatus
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider
import javax.inject.Inject
import javax.inject.Named

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SynchronizationPreferencesViewModel @Inject constructor(
    private val preferenceAccessor: PreferenceAccessor,
    private val workDb: WorkDatabase,
    @Named("GenericSync")
    private val authWrapper: AuthLayerWrapper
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
}