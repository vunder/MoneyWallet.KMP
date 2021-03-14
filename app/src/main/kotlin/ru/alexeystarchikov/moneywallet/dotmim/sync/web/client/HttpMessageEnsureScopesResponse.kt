package ru.alexeystarchikov.moneywallet.dotmim.sync.web.client

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ServerScopeInfo

data class HttpMessageEnsureScopesResponse(
        @SerializedName("sc")
        var syncContext: SyncContext,

        @SerializedName("serverscope")
        var serverScopeInfo: ServerScopeInfo
)
