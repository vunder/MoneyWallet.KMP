package ru.alexeystarchikov.moneywallet.dotmim.sync

import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbScopeBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncStage
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ScopeInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup
import java.util.*

class LocalOrchestrator(
        provider: CoreProvider,
        options: SyncOptions,
        setup: SyncSetup,
        scopeName: String = SyncOptions.DefaultScopeName
) : BaseOrchestrator(provider, options, setup, scopeName) {
    fun beginSession() {
        if (startTime == null)
            startTime = Calendar.getInstance(Locale.getDefault()).timeInMillis

        val ctx = getContext()
        ctx.syncStage = SyncStage.BeginSession
    }

    fun getClientScope(): ScopeInfo {
        val scopeBuilder = getScopeBuilder(this.options.scopeInfoTableName)
        val exists = scopeBuilder.existsScopeInfoTable()
        if (!exists)
            scopeBuilder.createScopeInfoTable()
        return getClientScopeInternal(this.getContext(), scopeName, scopeBuilder)
    }

    private fun getClientScopeInternal(ctx: SyncContext, scopeName: String, scopeBuilder: DbScopeBuilder): ScopeInfo {
        val scopes = scopeBuilder.getAllScopes(scopeName)
        if (scopes.isEmpty()) {
            var scope = ScopeInfo(
                    id = UUID.randomUUID(),
                    name = scopeName,
                    isNewScope = true,
                    lastSync = null,
                    lastServerSyncTimestamp = null,
                    lastSyncTimestamp = null,
                    version = SyncVersion.current
            )
            scope = saveClientScopeInternal(scope, scopeBuilder)
            scopes.add(scope)
        }

        val localScope = scopes.first()
        scopes.forEach { scope ->
            scope.isNewScope = scope.lastSync == null
        }
        localScope.schema?.ensureSchema()

        return localScope
    }

    private fun saveClientScopeInternal(scope: ScopeInfo, scopeBuilder: DbScopeBuilder): ScopeInfo {
        val scopeExists = scopeBuilder.existsScopeInfo(scope.id)
        return if (scopeExists)
            scopeBuilder.updateScope(scope)
        else
            scopeBuilder.insertScope(scope)
    }
}
