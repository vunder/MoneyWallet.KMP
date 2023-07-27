package ru.alexeystarchikov.moneywallet.preferences

import androidx.lifecycle.ViewModel
import androidx.paging.Pager
import androidx.paging.PagingConfig
import dagger.hilt.android.lifecycle.HiltViewModel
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
                enablePlaceholders = true,
                prefetchDistance = 50,
                pageSize = 25,
                initialLoadSize = 50
            )
            Pager(config = config, pagingSourceFactory = factory).flow
        }
}
