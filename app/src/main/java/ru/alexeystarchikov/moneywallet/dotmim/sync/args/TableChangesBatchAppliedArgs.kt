package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.TableChangesApplied

/**
 * Event args raised when a batch changes is applied on a datasource
 */
class TableChangesBatchAppliedArgs(
        context: SyncContext,
        val tableChangesApplied: TableChangesApplied
) : ProgressArgs(context) {
    override val message: String
        get() = "[${this.tableChangesApplied.tableName}] [${this.tableChangesApplied.state}] " +
                "Applied:(${this.tableChangesApplied.applied}) Total:(${this.tableChangesApplied.totalAppliedCount}/${this.tableChangesApplied.totalRowsCount.toDouble()})."

    override val eventId: Int
        get() = 13150
}
