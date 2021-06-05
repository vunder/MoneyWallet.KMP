package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.batch.BatchInfo

class HttpBatchesDownloadingArgs(
        context: SyncContext,
        val startTime: Long,
        val serverBatchInfo: BatchInfo,
        val host: String
) : ProgressArgs(context) {
    override val message: String
        get() = "Downloading Batches. Scope Name:${this.context.scopeName}. Batches Count:${this.serverBatchInfo.batchPartsInfo?.size ?: 1}. Rows Count:${this.serverBatchInfo.rowsCount}"

    override val eventId: Int
        get() = 20200

    override val source: String
        get() = host
}
