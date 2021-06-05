package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesApplied


/**
 * Event args generated after changes applied
 */
class DatabaseChangesAppliedArgs(
        context: SyncContext,
        val changesApplied: DatabaseChangesApplied
) : ProgressArgs(context) {
    override val message: String
        get() = "[Total] Applied:${changesApplied.totalAppliedChanges}. Conflicts:${changesApplied.totalResolvedConflicts}."

    override val eventId: Int
        get() = 1150
}
