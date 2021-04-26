package ru.alexeystarchikov.moneywallet.dotmim.sync.web.client

import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ScopeInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.ContainerSet

@Serializable
data class HttpMessageSendChangesRequest(
        @SerialName("sc")
        var syncContext: SyncContext,

        @SerialName("scope")
        var scope: ScopeInfo?,

        @SerialName("bi")
        @Required
        var batchIndex: Int = 0,

        @SerialName("bc")
        var batchCount: Int = 0,

        @SerialName("islb")
        @Required
        var isLastBatch: Boolean = false,

        @SerialName("changes")
        @Required
        var changes: ContainerSet? = null
)
