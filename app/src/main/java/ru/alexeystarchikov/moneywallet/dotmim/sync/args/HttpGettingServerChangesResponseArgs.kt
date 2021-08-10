package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.batch.BatchInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesApplied
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesSelected
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.ContainerSet
import ru.alexeystarchikov.moneywallet.dotmim.sync.web.client.HttpMessageSendChangesResponse

class HttpGettingServerChangesResponseArgs(
    val batchInfo: BatchInfo,
    val batchIndex: Int,
    val batchRowsCount: Int,
    syncContext: SyncContext,
    val host: String,
) : ProgressArgs(syncContext) {
    override val source: String
        get() = this.host

    override val message: String
        get() {
            val batchesCount = this.batchInfo.batchPartsInfo?.size ?: 1
            return "Downloaded Batch Changes. (${this.batchIndex + 1}/${batchesCount}). Rows:($batchRowsCount/${this.batchInfo.rowsCount})."
        }

    override val eventId: Int
        get() = 20150
}

/**
 * Intercept the provider when a batch changes has been downloaded from server side
 */
fun BaseOrchestrator.onHttpGettingChangesResponse(action: (HttpGettingServerChangesResponseArgs) -> Unit) =
    this.setInterceptor(action)
