package ru.alexeystarchikov.moneywallet.preferences.synchronization.application

import androidx.lifecycle.ViewModel
import androidx.paging.Pager
import androidx.paging.PagingConfig
import com.mimetis.dotmim.sync.SyncResult
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import kotlin.uuid.Uuid

class SynchronizationLogViewModel(
    private val database: IWorkDatabase,
    syncStatusProvider: SynchronizationStatusProvider
) : ViewModel() {
    val log = PagingConfig(
        enablePlaceholders = false,
        prefetchDistance = 50,
        pageSize = 25,
        initialLoadSize = 50,
        maxSize = 200 // Must be at least pageSize + 2*prefetchDist
    ).let { config ->
        Pager(
            config = config,
            pagingSourceFactory = {
                database.workDao.getWorkLog(syncStatusProvider.workName)
            }).flow
    }

    suspend fun getSyncResult(workId: Uuid): String {
        val log = database.worklogDao.get(workId)
            .map { log -> log.firstOrNull { x -> x.name == "SyncResult.finish" } }
            .firstOrNull()

        return if (log?.value.isNullOrBlank()) {
            val errors = database.worklogDao.get(workId)
                .map {
                    it.filter { x ->
                        (x.name != null) && (
                                x.name!!.contains(".exception.")
                                        || x.name!!.endsWith(".reason")
                                )
                    }
                }
                .firstOrNull()
                ?.map { it.value }
            return errors?.joinToString("\n") ?: "<empty>"
        } else
            Json.decodeFromString<SyncResult>(log?.value ?: return "")
                .toString()
    }
}
