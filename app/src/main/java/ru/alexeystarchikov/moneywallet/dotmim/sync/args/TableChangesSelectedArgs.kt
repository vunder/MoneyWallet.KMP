package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.TableChangesSelected
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncTable

/**
 * Contains statistics about selected changes from local provider
 */
class TableChangesSelectedArgs(
    context: SyncContext,
    /**
     * Gets the SyncTable instances containing all changes selected.
     * If you get this instance from a call from GetEstimatedChangesCount, this property is always null
     */
    val changes: SyncTable,

    /**
     * Gets the incremental summary of changes selected
     */
    val tableChangesSelected: TableChangesSelected
) : ProgressArgs(context) {
    override val message: String
        get() = "[${this.tableChangesSelected.tableName}] [Total] Upserts:${this.tableChangesSelected.upserts}. Deletes:${this.tableChangesSelected.deletes}. Total:${this.tableChangesSelected.totalChanges}."

    override val eventId: Int
        get() = 13050
}

/**
 * Intercept the provider action when changes are selected on each table defined in the configuration schema
 */
fun BaseOrchestrator.onTableChangesSelected(action: (TableChangesSelectedArgs) -> Unit) =
    this.setInterceptor(action)
