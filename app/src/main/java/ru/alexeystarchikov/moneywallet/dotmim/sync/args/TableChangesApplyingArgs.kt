package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.DataRowState
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncTable

/**
 * Event args before a table changes is going to be applied on a datasource
 */
class TableChangesApplyingArgs(
    context: SyncContext,

    /**
     * Gets the changes to be applied into the database
     */
    val table: SyncTable,

    /**
     * Gets the RowState of the applied rows
     */
    val state: DataRowState
) : ProgressArgs(context) {
    override val message: String
        get() = "Applying Changes To ${table.getFullName()}"

    override val eventId: Int
        get() = 13100

    var cancel = false
}

/**
 * Intercept the provider action when a table starts to apply changes
 */
fun BaseOrchestrator.onTableChangesApplying(action: (TableChangesApplyingArgs) -> Unit) =
    this.setInterceptor(action)
