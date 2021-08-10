package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.DataRowState
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncTable

/**
 * Event args before a batch changes is going to be applied on a datasource
 */
class TableChangesBatchApplyingArgs(
    context: SyncContext,

    /**
     * Gets the changes to be applied into the database
     */
    val changes: SyncTable,

    /**
     * Gets the RowState of the applied rows
     */
    val state: DataRowState
) : ProgressArgs(context) {
    var cancel: Boolean = false

    override val eventId: Int = 13100
    override val message: String = "Applying [${changes.tableName}] Batch. State:$state."
}

/**
 * Intercept the provider action when a batch changes is going to be applied on a table
 */
fun BaseOrchestrator.onTableChangesBatchApplying(action: (TableChangesBatchApplyingArgs) -> Unit) =
    this.setInterceptor(action)
