package ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators

import ru.alexeystarchikov.moneywallet.dotmim.sync.CoreProvider
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncOptions
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbScopeBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup
import java.util.*

abstract class BaseOrchestrator(
        protected var provider: CoreProvider,
        var options: SyncOptions,
        var setup: SyncSetup,
        var scopeName: String = SyncOptions.DefaultScopeName
) {
    var syncContext: SyncContext? = null
    var startTime: Long? = null

    protected fun getContext(): SyncContext {
        return syncContext ?: SyncContext(
                sessionId = UUID.randomUUID(),
                scopeName = this.scopeName
        )
    }

    fun getScopeBuilder(scopeInfoTableName: String): DbScopeBuilder =
            this.provider.getScopeBuilder(scopeInfoTableName)
}
