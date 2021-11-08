package ru.alexeystarchikov.moneywallet.domain

import android.content.Context

interface WorkerStorageRepository {
    suspend fun setStatus(
        context: Context,
        storageName: String,
        progress: Boolean,
        success: Boolean,
        log: List<String>
    )

    suspend fun getResults(context: Context, storageName: String): Triple<Long, Boolean, Boolean>

    companion object {
        const val DEBUG_LOG = "debug_log"
        const val LAST_EXECUTED_TIME = "last_executed_time"
        const val IS_PROGRESS = "is_progress"
        const val IS_SUCCESS = "is_success"
    }
}
