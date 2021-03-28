package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext

class HttpGettingServerChangesRequestArgs(
        /**
         * Gets the batch index that is asked to be retrieved from the server
         */
        val batchIndexRequested: Int,

        /**
         * Gets the last batch index received from the server
         */
        val lastBatchIndexReceived: Int,

        /**
         * Gets the batch count to be received from server
         */
        val batchCount: Int,
        context: SyncContext,
        val host: String
) : ProgressArgs(context) {
    override val message: String
        get() = if (this.batchCount <= 1)
            "Getting All Changes"
        else
            "Getting Batch Changes. (${this.batchIndexRequested + 1}/${this.batchCount})."

    override val source: String
        get() = host

    override val eventId: Int
        get() = 20100
}
