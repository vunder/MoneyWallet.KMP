package ru.alexeystarchikov.moneywallet.dotmim.sync.web.client

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ServerScopeInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet

@Serializable
data class HttpMessageEnsureSchemaResponse(
        @SerialName("sc")
        var syncContext: SyncContext,

        /**
         * Gets or Sets the schema because the ServerScopeInfo won't have it since it's marked (on purpose) as IgnoreDataMember (and then not serialized)
         */
        @SerialName("schema")
        var schema: SyncSet,

        /**
         * Gets or Sets the server scope info, from server
         */
        @SerialName("ssi")
        var serverScopeInfo: ServerScopeInfo
)
