package ru.alexeystarchikov.moneywallet.dotmim.sync

import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.*
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncTable
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup

abstract class CoreProvider {
    abstract val supportBulkOperations: Boolean
    abstract fun getScopeBuilder(scopeInfoTableName: String): DbScopeBuilder
    abstract fun getDatabaseBuilder(): DbBuilder
    abstract fun getTableBuilder(tableDescription: SyncTable, setup: SyncSetup): DbTableBuilder
    abstract fun getProviderTypeName(): String
    abstract fun getMetadata(): DbMetadata
    abstract fun getSyncAdapter(tableDescription: SyncTable, setup: SyncSetup): DbSyncAdapter

    /**
     * Get naming tables
     */
    abstract fun getParsers(tableDescription: SyncTable, setup: SyncSetup): Pair<ParserName, ParserName>
}
