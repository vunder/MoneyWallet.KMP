package ru.alexeystarchikov.moneywallet.preferences.synchronization.application

import androidx.lifecycle.ViewModel
import androidx.paging.Pager
import androidx.paging.PagingConfig
import com.benasher44.uuid.Uuid
import com.mimetis.dotmim.sync.SyncResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import javax.inject.Inject

@HiltViewModel
class SynchronizationLogViewModel @Inject constructor(
    private val database: WorkDatabase
) : ViewModel() {
    val log
        get() = run {
            val factory = database.workDao.getWorkLog(SynchronizationWorker::class.java.name)
                .asPagingSourceFactory()
            val config = PagingConfig(
                enablePlaceholders = false,
                prefetchDistance = 50,
                pageSize = 25,
                initialLoadSize = 50,
                maxSize = 200 // Must be at least pageSize + 2*prefetchDist
            )
            Pager(config = config, pagingSourceFactory = factory).flow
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
