package ru.alexeystarchikov.moneywallet.dotmim.sync

import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbScopeBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbTableBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncTable
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup

abstract class CoreProvider {
    abstract fun getScopeBuilder(scopeInfoTableName: String): DbScopeBuilder
    abstract fun getDatabaseBuilder(): DbBuilder
    abstract fun getTableBuilder(tableDescription: SyncTable, setup: SyncSetup): DbTableBuilder
    abstract fun getProviderTypeName(): String
}
