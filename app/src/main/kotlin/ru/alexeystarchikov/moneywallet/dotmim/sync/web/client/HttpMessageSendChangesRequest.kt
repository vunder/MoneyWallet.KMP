package ru.alexeystarchikov.moneywallet.dotmim.sync.web.client

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.ConflictResolutionPolicy
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesApplied
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesSelected
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ScopeInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.ContainerSet

data class HttpMessageSendChangesRequest(
        @SerializedName("sc")
        var syncContext: SyncContext,

        @SerializedName("scope")
        var scope: ScopeInfo?,

        @SerializedName("bi")
        var batchIndex: Int = 0,

        @SerializedName("bc")
        var batchCount: Int = 0,

        @SerializedName("islb")
        var isLastBatch: Boolean = false,

        @SerializedName("changes")
        var changes: ContainerSet? = null
)
