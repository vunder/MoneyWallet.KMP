package ru.alexeystarchikov.moneywallet.dotmim.sync

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncVersion.build
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncVersion.major
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncVersion.minor
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncVersion.toVersionInt
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbScopeBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncStage
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ScopeInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet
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
        return internalGetClientScope(this.getContext(), scopeName, scopeBuilder)
    }

    fun internalNeedsToUpgrade(context: SyncContext, scopeInfo: ScopeInfo): Boolean {
        val version = SyncVersion.ensureVersion(scopeInfo.version)
        return version.toVersionInt() < SyncVersion.current.toVersionInt()
    }

    fun upgrade(): ScopeInfo? {
        val ctx = getContext()
        val dbBuilder = provider.getDatabaseBuilder()
        dbBuilder.ensureDatabase()
        val schema = this.internalGetSchema(ctx)
        if (!schema.hasTables)
            throw MissingTablesException()

        val builder = getScopeBuilder(this.options.scopeInfoTableName)
        val exists = builder.existsScopeInfoTable()
        if (!exists)
            return null

        val scope = this.internalGetClientScope(ctx, this.scopeName, builder)
        return internalUpgrade(ctx, scope.schema!!, scope, builder)
    }

    /**
     * Migrate an old setup configuration to a new one. This method is usefull if you are changing your SyncSetup when a database has been already configured previously
     */
    fun migration(oldSetup: SyncSetup, schema: SyncSet) {
        val ctx = getContext()
        // Migrate the db structure
        this.internalMigration(ctx, schema, oldSetup, this.setup)

        // Get Scope Builder
        val scopeBuilder = this.getScopeBuilder(this.options.scopeInfoTableName)

        var localScope: ScopeInfo? = null

        val exists = scopeBuilder.existsScopeInfoTable()

        if (!exists)
            scopeBuilder.createScopeInfoTable()

        localScope = this.internalGetClientScope(ctx, this.scopeName, scopeBuilder)

        localScope.setup = this.setup
        localScope.schema = schema

        this.internalSaveScope(localScope, scopeBuilder)
    }

    private fun internalGetClientScope(ctx: SyncContext, scopeName: String, scopeBuilder: DbScopeBuilder): ScopeInfo {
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
            scope = internalSaveScope(scope, scopeBuilder)
            scopes.add(scope)
        }

        val localScope = scopes.first()
        scopes.forEach { scope ->
            scope.isNewScope = scope.lastSync == null
        }
        localScope.schema?.ensureSchema()

        return localScope
    }

    private fun internalSaveScope(scope: ScopeInfo, scopeBuilder: DbScopeBuilder): ScopeInfo {
        val scopeExists = scopeBuilder.existsScopeInfo(scope.id)
        return if (scopeExists)
            scopeBuilder.updateScope(scope)
        else
            scopeBuilder.insertScope(scope)
    }

    private fun internalUpgrade(context: SyncContext, schema: SyncSet, scopeInfo: ScopeInfo, builder: DbScopeBuilder): ScopeInfo {
        var version = SyncVersion.ensureVersion(scopeInfo.version)
        val oldVersion = version

        if (version.major() == 0) { //Major==0
//            if (version.minor()<=5)
//                version = upgdrateTo600Async(context, schema)
//
//            if (version.minor() == 6 && version.build() == 0)
//                version = upgdrateTo601Async(context, schema)
//
//            if (version.minor() == 6 && version.build() == 1)
//                version = upgdrateTo602Async(context, schema)

//            // last version of 0.6 Can be 0.6.2 or beta version 0.6.3 (that will never be released but still in the nuget packages available)
//            if (version.minor() == 6 && version.build() >= 2)
//                version = upgdrateTo700Async(context, schema)
        }

        var si = scopeInfo
        if (oldVersion.toVersionInt() != version.toVersionInt()) {
            si.version = version
            si = this.internalSaveScope(scopeInfo, builder)
        }
        return si
    }
}
