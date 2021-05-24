package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.web.client.HttpMessageSummaryResponse

class HttpBatchesDownloadedArgs(
        val httpSummary: HttpMessageSummaryResponse,
        context: SyncContext,
        val startTime: Long,
        val completeTime: Long,
        val host: String
):ProgressArgs(context) {
    override val eventId: Int
        get() = 20250
}
