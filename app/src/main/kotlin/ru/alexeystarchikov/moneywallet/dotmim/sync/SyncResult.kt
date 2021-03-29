package ru.alexeystarchikov.moneywallet.dotmim.sync

import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesApplied
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesSelected
import java.util.*
import kotlin.math.max

/**
 * Context of the current Sync session
 * Encapsulates data changes and metadata for a synchronization session.
 */
data class SyncResult(
        /**
         * Current Session, in progress
         */
        var sessionId: UUID,

        /**
         * Gets or sets the time when a sync sessionn started.
         */
        var startTime: Long,

        /**
         * Gets or sets the time when a sync session ended.
         */
        var completeTime: Long,

        /**
         * Gets or Sets the ScopeName for this sync session
         */
        var scopeName: String = "",

        /**
         * Gets the number of sync errors
         */
        var totalSyncErrors: Int = 0,

        ) {
    /**
     * Gets or Sets the summary of client changes that where applied on the server
     */
    lateinit var changesAppliedOnServer: DatabaseChangesApplied

    /**
     * Gets or Sets the summary of server changes that where applied on the client
     */
    lateinit var changesAppliedOnClient: DatabaseChangesApplied

    /**
     * Gets or Sets the summary of server changes that where applied on the client
     */
    var snapshotChangesAppliedOnClient: DatabaseChangesApplied? = null

    /**
     * Gets or Sets the summary of client changes to be applied on the server
     */
    var clientChangesSelected: DatabaseChangesSelected? = null

    /**
     * Gets or Sets the summary of server changes selected to be applied on the client
     */
    lateinit var serverChangesSelected: DatabaseChangesSelected

    /**
     * Gets the number of changes applied on the client
     */
    val totalChangesApplied: Int
        get() = this.changesAppliedOnClient.totalAppliedChanges + (this.snapshotChangesAppliedOnClient?.totalAppliedChanges
                ?: 0)

    /**
     * Gets total number of changes downloaded from server.
     */
    val totalChangesDownloaded: Int
        get() = this.serverChangesSelected.totalChangesSelected + (this.snapshotChangesAppliedOnClient?.totalAppliedChanges
                ?: 0)

    /**
     * Gets the number of change uploaded to the server
     */
    val totalChangesUploaded: Int?
        get() = this.clientChangesSelected?.totalChangesSelected

    /**
     * Gets the number of conflicts resolved
     */
    val totalResolvedConflicts: Int
        get() = max(this.changesAppliedOnClient.totalResolvedConflicts, this.changesAppliedOnServer.totalResolvedConflicts)
}
