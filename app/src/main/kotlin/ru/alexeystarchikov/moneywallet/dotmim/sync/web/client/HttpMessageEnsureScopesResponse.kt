package ru.alexeystarchikov.moneywallet.dotmim.sync.web.client

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ServerScopeInfo

@Serializable
data class HttpMessageEnsureScopesResponse(
        @SerialName("sc")
        var syncContext: SyncContext,

        @SerialName("serverscope")
        var serverScopeInfo: ServerScopeInfo
)
