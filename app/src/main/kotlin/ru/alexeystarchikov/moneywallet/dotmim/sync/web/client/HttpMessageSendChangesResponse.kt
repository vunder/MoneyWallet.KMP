package ru.alexeystarchikov.moneywallet.dotmim.sync.web.client

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.ConflictResolutionPolicy
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesApplied
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesSelected
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.ContainerSet

@Serializable
data class HttpMessageSendChangesResponse(
        @SerialName("ss")
        var serverStep: HttpStep,

        @SerialName("sc")
        var syncContext: SyncContext,

        @SerialName("bi")
        var batchIndex: Int,

        @SerialName("bc")
        var batchCount: Int?,

        @SerialName("islb")
        var isLastBatch: Boolean,

        @SerialName("rct")
        var remoteClientTimestamp: Long,

        @SerialName("changes")
        var changes: ContainerSet?,

        @SerialName("scs")
        var serverChangesSelected: DatabaseChangesSelected?,

        @SerialName("cca")
        var clientChangesApplied: DatabaseChangesApplied?,

        @SerialName("policy")
        var conflictResolutionPolicy: ConflictResolutionPolicy
)
