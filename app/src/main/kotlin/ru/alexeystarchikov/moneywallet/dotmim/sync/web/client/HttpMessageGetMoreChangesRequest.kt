package ru.alexeystarchikov.moneywallet.dotmim.sync.web.client

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext

@Serializable
data class HttpMessageGetMoreChangesRequest(
        @SerialName("sc")
        var syncContext: SyncContext,

        @SerialName("bireq")
        var batchIndexRequested: Int
)
