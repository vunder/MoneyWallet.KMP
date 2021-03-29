package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesApplied
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesSelected
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.ContainerSet
import ru.alexeystarchikov.moneywallet.dotmim.sync.web.client.HttpMessageSendChangesResponse

class HttpGettingServerChangesResponseArgs(
        val response: HttpMessageSendChangesResponse,
        val host: String,
        val batchIndex: Int = response.batchIndex,
        val batchCount: Int? = response.batchCount,
        val isLastBatch: Boolean = response.isLastBatch,
        val changes: ContainerSet? = response.changes,
        val remoteClientTimestamp: Long = response.remoteClientTimestamp,
        val serverChangesSelected: DatabaseChangesSelected? = response.serverChangesSelected,
        val clientChangesApplied: DatabaseChangesApplied? = response.clientChangesApplied
) : ProgressArgs(response.syncContext) {
    override val source: String
        get() = this.host

    override val message: String
        get() = if (this.batchCount == 0 && this.batchIndex == 0)
            "Downloaded All Changes. Rows:${this.changes?.rowsCount()}. Total Rows: ${this.serverChangesSelected?.totalChangesSelected}."
        else
            "Downloaded Batch Changes. (${this.batchIndex + 1}/${this.batchCount}). Rows:${this.changes?.rowsCount()}. Total Rows: ${this.serverChangesSelected?.totalChangesSelected}."
}
