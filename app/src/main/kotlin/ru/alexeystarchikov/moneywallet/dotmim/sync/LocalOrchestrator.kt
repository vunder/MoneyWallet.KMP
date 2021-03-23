package ru.alexeystarchikov.moneywallet.dotmim.sync

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncVersion.major
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncVersion.toVersionInt
import ru.alexeystarchikov.moneywallet.dotmim.sync.batch.BatchInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbScopeBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncStage
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncWay
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesSelected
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

    /**
     * Get changes from local database
     */
    fun getChanges(localScopeInfo: ScopeInfo? = null): Triple<Long, BatchInfo?, DatabaseChangesSelected?> {
        val ctx = getContext()
        var localScopeInfo = localScopeInfo

        // Output
        // Output
        var clientTimestamp = 0L
        var clientBatchInfo: BatchInfo? = null
        var clientChangesSelected: DatabaseChangesSelected? = null

        // Get local scope, if not provided
        if (localScopeInfo == null)
        {
            val scopeBuilder = this.getScopeBuilder(this.options.scopeInfoTableName)

            val exists =  scopeBuilder.existsScopeInfoTable()

            if (!exists)
                scopeBuilder.createScopeInfoTable()

            localScopeInfo = this.internalGetClientScope(ctx, this.scopeName, scopeBuilder)
        }

        // If no schema in the client scope. Maybe the client scope table does not exists, or we never get the schema from server
        if (localScopeInfo.schema == null)
            throw MissingLocalOrchestratorSchemaException()

        // On local, we don't want to chase rows from "others"
        // We just want our local rows, so we dont exclude any remote scope id, by setting scope id to NULL
        var remoteScopeId:UUID? = null
        // lastSyncTS : get lines inserted / updated / deteleted after the last sync commited
        var lastSyncTS = localScopeInfo.lastSyncTimestamp
        // isNew : If isNew, lasttimestamp is not correct, so grab all
        val isNew = localScopeInfo.isNewScope
        //Direction set to Upload
        ctx.syncWay = SyncWay.Upload

        // JUST before the whole process, get the timestamp, to be sure to
        // get rows inserted / updated elsewhere since the sync is not over
        clientTimestamp = this.internalGetLocalTimestamp()

        // Locally, if we are new, no need to get changes
        if (isNew)
            (clientBatchInfo, clientChangesSelected) = this.internalGetEmptyChanges(localScopeInfo.schema!!, this.options.batchSize, this.options.batchDirectory)
        else
        ( clientBatchInfo, clientChangesSelected)  = this.internalGetChanges(ctx, localScopeInfo.schema, this.options.batchSize, this.options.batchDirectory)

        return (clientTimestamp, clientBatchInfo, clientChangesSelected)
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

    /**
     * Generate an empty BatchInfo
     */
    private fun internalGetEmptyChanges(schema: SyncSet, batchSize: Int, batchDirectory: String):Pair<BatchInfo?, DatabaseChangesSelected?> {
        // Get config
        val isBatched = batchSize > 0;

        // Create the batch info, in memory
        val batchInfo = BatchInfo(!isBatched, schema, batchDirectory)

        // Create a new empty in-memory batch info
        return Pair(batchInfo, DatabaseChangesSelected())
    }

    /**
     * Gets a batch of changes to synchronize when given batch size,
     * destination knowledge, and change data retriever parameters.
     * @return A @see DbSyncContext object that will be used to retrieve the modified data.
     */
    private fun internalGetChanges(context: SyncContext, schema: SyncSet, batchSize: Int, batchDirectory: String):Triple<SyncContext, BatchInfo?, DatabaseChangesSelected?> {

    }
}
