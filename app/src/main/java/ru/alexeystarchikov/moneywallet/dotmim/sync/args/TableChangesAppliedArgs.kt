package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.DataRowState
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncTable

/**
 * Event args raised when all changes for a table have been applied on a datasource
 */
class TableChangesAppliedArgs(
    context: SyncContext,

    /**
     * Gets the RowState of the applied rows
     */
    val state: DataRowState,

    /**
     * Gets the changes to be applied into the database
     */
    val table: SyncTable
) : ProgressArgs(context) {
    override val message: String
        get() = "Applying Changes To ${table.getFullName()}"

    override val eventId: Int
        get() = 13150
}

/**
 * Intercept the provider action when a all changes have been applied on a datasource table
 */
fun BaseOrchestrator.onTableChangesApplied(func: (TableChangesAppliedArgs) -> Unit) =
    this.on(func)
