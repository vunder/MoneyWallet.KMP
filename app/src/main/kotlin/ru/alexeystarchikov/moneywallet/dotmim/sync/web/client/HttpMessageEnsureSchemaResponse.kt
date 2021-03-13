package ru.alexeystarchikov.moneywallet.dotmim.sync.web.client

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ServerScopeInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet

data class HttpMessageEnsureSchemaResponse(
        @SerializedName("sc")
        var syncContext: SyncContext,

        /**
         * Gets or Sets the schema because the ServerScopeInfo won't have it since it's marked (on purpose) as IgnoreDataMember (and then not serialized)
         */
        @SerializedName("schema")
        var schema: SyncSet,

        /**
         * Gets or Sets the server scope info, from server
         */
        @SerializedName("ssi")
        var serverScopeInfo: ServerScopeInfo
)
