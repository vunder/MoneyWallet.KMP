package ru.alexeystarchikov.moneywallet.dotmim.sync.web.client

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext

data class HttpMessageEnsureScopesRequest(
        @SerializedName("sc")
        var syncContext: SyncContext
)
