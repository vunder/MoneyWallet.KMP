package ru.alexeystarchikov.moneywallet.dotmim.sync.builders

import ru.alexeystarchikov.moneywallet.dotmim.sync.manager.DbRelationDefinition
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncColumn
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncTable
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup

abstract class DbTableBuilder(
        val tableDescription: SyncTable,
        protected val tableName: ParserName,
        protected val trackingTableName: ParserName,
        protected val setup: SyncSetup
) {
    abstract fun existsTable(): Boolean

    /**
     * Gets a columns list from the datastore
     */
    abstract fun getColumns(): List<SyncColumn>

    /**
     * Get all primary keys. If composite, must be ordered
     */
    abstract fun getPrimaryKeys(): List<SyncColumn>

    /**
     * Gets all relations from a current table. If composite, must be ordered
     */
    abstract fun getRelations(): List<DbRelationDefinition>

    abstract fun createTable()

    abstract fun existsTrackingTable(): Boolean

    abstract fun createTrackingTable(): Boolean

    abstract fun existsTrigger(triggerType: DbTriggerType): Boolean

    abstract fun dropTrigger(triggerType: DbTriggerType)

    abstract fun createTrigger(triggerType: DbTriggerType)

    abstract fun existsTriggerCommand(triggerType: DbTriggerType): Boolean

    abstract fun dropTrackingTable()
    abstract fun dropTable()
}
