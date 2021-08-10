package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.batch.BatchInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator

/**
 * Represents a request made to the server to get the server scope info
 */
class HttpBatchesDownloadingArgs(
    context: SyncContext,
    val startTime: Long,
    val serverBatchInfo: BatchInfo,
    val host: String
) : ProgressArgs(context) {
    override val message: String =
        "Downloading Batches. Scope Name:${this.context.scopeName}. Batches Count:${this.serverBatchInfo.batchPartsInfo?.size ?: 1}. Rows Count:${this.serverBatchInfo.rowsCount}"
    override val eventId: Int = 20200
    override val source: String = host
}

/**
 * Intercept the provider when batches are about to be downloaded
 */
fun BaseOrchestrator.onHttpBatchesDownloadingArgs(action: (HttpBatchesDownloadingArgs) -> Unit) =
    this.setInterceptor(action)
