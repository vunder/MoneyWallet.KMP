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
        var batchIndex: Int,

        @SerializedName("bc")
        var batchCount: Int,

        @SerializedName("islb")
        var isLastBatch: Boolean,

        @SerializedName("changes")
        var changes: ContainerSet?
)
