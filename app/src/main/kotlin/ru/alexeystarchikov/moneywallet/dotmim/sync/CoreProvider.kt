package ru.alexeystarchikov.moneywallet.dotmim.sync

import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbScopeBuilder

abstract class CoreProvider {
    abstract fun getScopeBuilder(scopeInfoTableName: String): DbScopeBuilder
}
