package ru.alexeystarchikov.moneywallet.dotmim.sync

import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbScopeBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbTableBuilder

abstract class CoreProvider {
    abstract fun getScopeBuilder(scopeInfoTableName: String): DbScopeBuilder
    abstract fun getDatabaseBuilder(): DbBuilder
}
