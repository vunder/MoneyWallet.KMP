package ru.alexeystarchikov.moneywallet.dotmim.sync.builders

import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ScopeInfo
import java.util.*

abstract class DbScopeBuilder(
        protected val scopeInfoTableName: String
) {
    abstract fun existsScopeInfoTable(): Boolean
    abstract fun createScopeInfoTable()
    abstract fun getAllScopes(scopeName: String): MutableList<ScopeInfo>
    abstract fun existsScopeInfo(scopeId: UUID): Boolean
    abstract fun insertScope(scopeInfo: ScopeInfo): ScopeInfo
    abstract fun updateScope(scopeInfo: ScopeInfo): ScopeInfo
}
