package ru.alexeystarchikov.moneywallet.dotmim.sync.web.client

import com.google.gson.annotations.SerializedName
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.ConflictResolutionPolicy
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesApplied
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesSelected
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.ContainerSet

data class HttpMessageSendChangesResponse(
        @SerializedName("ss")
        var serverStep: HttpStep,

        @SerializedName("sc")
        var syncContext: SyncContext,

        @SerializedName("bi")
        var batchIndex: Int,

        @SerializedName("bc")
        var batchCount: Int?,

        @SerializedName("islb")
        var isLastBatch: Boolean,

        @SerializedName("rct")
        var remoteClientTimestamp: Long,

        @SerializedName("changes")
        var changes: ContainerSet?,

        @SerializedName("scs")
        var serverChangesSelected: DatabaseChangesSelected?,

        @SerializedName("cca")
        var clientChangesApplied: DatabaseChangesApplied?,

        @SerializedName("policy")
        var conflictResolutionPolicy: ConflictResolutionPolicy
)
