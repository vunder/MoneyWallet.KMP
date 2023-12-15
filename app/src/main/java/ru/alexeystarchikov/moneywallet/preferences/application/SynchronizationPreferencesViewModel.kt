package ru.alexeystarchikov.moneywallet.preferences.application

import androidx.lifecycle.ViewModel
import com.mimetis.dotmim.sync.SyncResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.preferences.domain.SyncStatus
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import javax.inject.Inject

@HiltViewModel
class SynchronizationPreferencesViewModel @Inject constructor(
    private val preferenceAccessor: PreferenceAccessor,
    private val workDb: WorkDatabase
) : ViewModel() {
    val syncEnabled
        get() = preferenceAccessor.syncEnabled

    val latestStatusFlow = workDb.workDao.lastTaskWork(SynchronizationWorker::class.java.name)
        .filterNotNull()
        .flatMapLatest { work -> workDb.worklogDao.get(work.id).map { work to it } }
        .map { log ->
            val syncResultLog =
                log.second.firstOrNull { x -> x.name == "SyncResult.finish" }
            val syncResultString = syncResultLog?.value

            val totalChanges = if (!syncResultString.isNullOrBlank()) {
                val syncResult =
                    Json.decodeFromString<SyncResult>(syncResultString)
                (syncResult.changesAppliedOnClient?.totalAppliedChanges ?: 0) +
                        (syncResult.changesAppliedOnServer?.totalAppliedChanges
                            ?: 0)
            } else {
                0
            }

            SyncStatus(
                log.first.startDate,
                log.first.status,
                totalChanges
            )
        }
}