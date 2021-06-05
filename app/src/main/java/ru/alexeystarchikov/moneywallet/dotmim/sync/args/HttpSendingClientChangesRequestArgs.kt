package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.web.client.HttpMessageSendChangesRequest

class HttpSendingClientChangesRequestArgs(
        val request: HttpMessageSendChangesRequest,
        val rowsCount: Int,
        val totalRowsCount: Int,
        val host: String
) : ProgressArgs(request.syncContext) {
    override val source: String
        get() = this.host

    override val message: String
        get() = if (this.request.batchCount == 0 && this.request.batchIndex == 0)
            "Sending All Changes. Rows:${this.rowsCount}. Waiting Server Response..."
        else
            "Sending Batch Changes. Batches: (${this.request.batchIndex + 1}/${this.request.batchCount}). Rows: (${this.rowsCount}/${this.totalRowsCount}). Waiting Server Response..."
}
