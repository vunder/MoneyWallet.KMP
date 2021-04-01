package ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators

import ru.alexeystarchikov.moneywallet.dotmim.sync.*
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncVersion.major
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncVersion.toVersionInt
import ru.alexeystarchikov.moneywallet.dotmim.sync.args.ProgressArgs
import ru.alexeystarchikov.moneywallet.dotmim.sync.args.SessionBeginArgs
import ru.alexeystarchikov.moneywallet.dotmim.sync.args.SessionEndArgs
import ru.alexeystarchikov.moneywallet.dotmim.sync.batch.BatchInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbScopeBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.*
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.*
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ScopeInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.ContainerTable
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup
import java.io.File
import java.util.*

class LocalOrchestrator(
        provider: CoreProvider,
        options: SyncOptions,
        setup: SyncSetup,
        scopeName: String = SyncOptions.DefaultScopeName
) : BaseOrchestrator(provider, options, setup, scopeName) {
    fun beginSession(progress: Progress<ProgressArgs>?) {
        if (startTime == null)
            startTime = Calendar.getInstance(Locale.getDefault()).timeInMillis

        val ctx = getContext()
        ctx.syncStage = SyncStage.BeginSession

        // Progress & interceptor
        val sessionArgs = SessionBeginArgs(ctx)
//        await this.InterceptAsync(sessionArgs, cancellationToken)
        this.reportProgress(ctx, progress, sessionArgs)
    }

    /**
     * Called when the sync is over
     */
    fun endSession(progress: Progress<ProgressArgs>?) {
        if (startTime == null)
            startTime = Calendar.getInstance(Locale.getDefault()).timeInMillis

        val ctx = getContext()
        ctx.syncStage = SyncStage.EndSession

        // Progress & interceptor
        val sessionArgs = SessionEndArgs(ctx)
//        await this.InterceptAsync(sessionArgs, cancellationToken)
        this.reportProgress(ctx, progress, sessionArgs)
    }

    fun getClientScope(progress: Progress<ProgressArgs>? = null): ScopeInfo {
        val scopeBuilder = getScopeBuilder(this.options.scopeInfoTableName)
        val exists = scopeBuilder.existsScopeInfoTable()
        if (!exists)
            scopeBuilder.createScopeInfoTable()
        return internalGetClientScope(this.getContext(), scopeName, scopeBuilder, progress)
    }

    fun internalNeedsToUpgrade(context: SyncContext, scopeInfo: ScopeInfo): Boolean {
        val version = SyncVersion.ensureVersion(scopeInfo.version)
        return version.toVersionInt() < SyncVersion.current.toVersionInt()
    }

    fun getSchema(progress: Progress<ProgressArgs>? = null): SyncSet =
            this.internalGetSchema(this.getContext(), progress)

    fun upgrade(progress: Progress<ProgressArgs>?): ScopeInfo? {
        val ctx = getContext()
        val dbBuilder = provider.getDatabaseBuilder()
        dbBuilder.ensureDatabase()
        val schema = this.internalGetSchema(ctx, progress)
        if (!schema.hasTables)
            throw MissingTablesException()

        val builder = getScopeBuilder(this.options.scopeInfoTableName)
        val exists = builder.existsScopeInfoTable()
        if (!exists)
            return null

        val scope = this.internalGetClientScope(ctx, this.scopeName, builder, progress)
        return internalUpgrade(ctx, scope.schema!!, scope, builder, progress)
    }

    /**
     * Migrate an old setup configuration to a new one. This method is usefull if you are changing your SyncSetup when a database has been already configured previously
     */
    fun migration(oldSetup: SyncSetup, schema: SyncSet, progress: Progress<ProgressArgs>?) {
        val ctx = getContext()
        // Migrate the db structure
        this.internalMigration(ctx, schema, oldSetup, this.setup)

        // Get Scope Builder
        val scopeBuilder = this.getScopeBuilder(this.options.scopeInfoTableName)

        val localScope: ScopeInfo?

        val exists = scopeBuilder.existsScopeInfoTable()

        if (!exists)
            scopeBuilder.createScopeInfoTable()

        localScope = this.internalGetClientScope(ctx, this.scopeName, scopeBuilder, progress)

        localScope.setup = this.setup
        localScope.schema = schema

        this.internalSaveScope(localScope, scopeBuilder, progress)
    }

    /**
     * Get changes from local database
     */
    fun getChanges(localScopeInfo: ScopeInfo? = null, progress: Progress<ProgressArgs>?): Triple<Long, BatchInfo?, DatabaseChangesSelected?> {
        val ctx = getContext()
        var scopeInfo = localScopeInfo

        // Output
        // Output
        val clientTimestamp: Long
        val clientBatchInfo: BatchInfo?
        val clientChangesSelected: DatabaseChangesSelected?

        // Get local scope, if not provided
        if (scopeInfo == null) {
            val scopeBuilder = this.getScopeBuilder(this.options.scopeInfoTableName)

            val exists = scopeBuilder.existsScopeInfoTable()

            if (!exists)
                scopeBuilder.createScopeInfoTable()

            scopeInfo = this.internalGetClientScope(ctx, this.scopeName, scopeBuilder, progress)
        }

        // If no schema in the client scope. Maybe the client scope table does not exists, or we never get the schema from server
        if (scopeInfo.schema == null)
            throw MissingLocalOrchestratorSchemaException()

        // On local, we don't want to chase rows from "others"
        // We just want our local rows, so we dont exclude any remote scope id, by setting scope id to NULL
        val remoteScopeId: UUID? = null
        // lastSyncTS : get lines inserted / updated / deteleted after the last sync commited
        val lastSyncTS = scopeInfo.lastSyncTimestamp
        // isNew : If isNew, lasttimestamp is not correct, so grab all
        val isNew = scopeInfo.isNewScope
        //Direction set to Upload
        ctx.syncWay = SyncWay.Upload

        // JUST before the whole process, get the timestamp, to be sure to
        // get rows inserted / updated elsewhere since the sync is not over
        clientTimestamp = this.internalGetLocalTimestamp()

        // Creating the message
        val message = MessageGetChangesBatch(
                remoteScopeId,
                scopeInfo.id,
                isNew,
                lastSyncTS,
                scopeInfo.schema!!,
                this.setup,
                this.options.batchSize,
                this.options.batchDirectory
        )

        // Locally, if we are new, no need to get changes
        if (isNew) {
            val (emptyBatch, emptyChanges) = this.internalGetEmptyChanges(message)
            clientBatchInfo = emptyBatch
            clientChangesSelected = emptyChanges
        } else {
            val (_, batch, changes) = this.internalGetChanges(ctx, message)
            clientBatchInfo = batch
            clientChangesSelected = changes
        }

        return Triple(clientTimestamp, clientBatchInfo, clientChangesSelected)
    }

    private fun internalUpgrade(context: SyncContext, schema: SyncSet, scopeInfo: ScopeInfo,
                                builder: DbScopeBuilder, progress: Progress<ProgressArgs>?): ScopeInfo {
        val version = SyncVersion.ensureVersion(scopeInfo.version)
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
            si = this.internalSaveScope(scopeInfo, builder, progress)
        }
        return si
    }

    /**
     * Apply a snapshot locally
     */
    internal fun applySnapshot(clientScopeInfo: ScopeInfo, serverBatchInfo: BatchInfo?,
                               clientTimestamp: Long, remoteClientTimestamp: Long,
                               progress: Progress<ProgressArgs>?): Pair<DatabaseChangesApplied, ScopeInfo> {
        if (serverBatchInfo == null)
            return Pair(DatabaseChangesApplied(), clientScopeInfo)

        // Get context or create a new one
        val ctx = this.getContext()

        // store value
        val isNew = clientScopeInfo.isNewScope

        ctx.syncStage = SyncStage.SnapshotApplying

        // Applying changes and getting the new client scope info
        val (changesApplied, newClientScopeInfo) = this.applyChanges(clientScopeInfo, clientScopeInfo.schema!!, serverBatchInfo,
                clientTimestamp, remoteClientTimestamp, ConflictResolutionPolicy.ServerWins, false, DatabaseChangesSelected(), progress)

        // re-apply scope is new flag
        newClientScopeInfo.isNewScope = isNew

        return Pair(changesApplied, newClientScopeInfo)
    }

    /**
     * Apply changes locally
     */
    internal fun applyChanges(scope: ScopeInfo, schema: SyncSet, serverBatchInfo: BatchInfo,
                              clientTimestamp: Long, remoteClientTimestamp: Long,
                              policy: ConflictResolutionPolicy, snapshotApplied: Boolean,
                              allChangesSelected: DatabaseChangesSelected,
                              progress: Progress<ProgressArgs>?): Pair<DatabaseChangesApplied, ScopeInfo> {
        var ctx = getContext()

        var clientChangesApplied: DatabaseChangesApplied? = null

        // lastSyncTS : apply lines only if they are not modified since last client sync
        val lastSyncTS = scope.lastSyncTimestamp
        // isNew : if IsNew, don't apply deleted rows from server
        val isNew = scope.isNewScope
        // We are in downloading mode
        ctx.syncWay = SyncWay.Download

        // Create the message containing everything needed to apply changes
        val applyChanges = MessageApplyChanges(scope.id, UUID.fromString("00000000-0000-0000-0000-000000000000"), isNew, lastSyncTS, schema, this.setup, policy,
                this.options.disableConstraintsOnApplyChanges,
                this.options.useBulkOperations, this.options.cleanMetadatas, this.options.cleanFolder, snapshotApplied,
                serverBatchInfo)

        // Call apply changes on provider
        val (ctxNew, clientChangesAppliedNew) = this.internalApplyChanges(ctx, applyChanges, progress)
        ctx = ctxNew
        clientChangesApplied = clientChangesAppliedNew

        // check if we need to delete metadatas
        if (this.options.cleanMetadatas && clientChangesApplied.totalAppliedChanges > 0 && lastSyncTS != null)
            this.internalDeleteMetadatas(ctx, schema, this.setup, lastSyncTS, progress)

        // now the sync is complete, remember the time
        this.completeTime = Calendar.getInstance(Locale.getDefault()).timeInMillis

        // generate the new scope item
        scope.isNewScope = false
        scope.lastSync = this.completeTime
        scope.lastSyncTimestamp = clientTimestamp
        scope.lastServerSyncTimestamp = remoteClientTimestamp
        scope.lastSyncDuration = this.completeTime!! - this.startTime!!
        scope.setup = this.setup

        // Write scopes locally
        val scopeBuilder = this.getScopeBuilder(this.options.scopeInfoTableName)

        this.internalSaveScope(scope, scopeBuilder, progress)

        return Pair(clientChangesApplied, scope)
    }

    /**
     * Update all untracked rows from the client database
     */
    fun updateUntrackedRows(schema: SyncSet, progress: Progress<ProgressArgs>? = null): Boolean {
        // If schema does not have any table, just return
        if (!schema.hasTables)
            throw MissingTablesException()

        // Update untracked rows
        for (table in schema.tables) {
            val syncAdapter = this.getSyncAdapter(table, this.setup)
            this.internalUpdateUntrackedRows(this.getContext(), syncAdapter)
        }

        return true
    }

    /**
     * Internal update untracked rows routine
     */
    private fun internalUpdateUntrackedRows(ctx: SyncContext, syncAdapter: DbSyncAdapter): Int =
            syncAdapter.updateUntrackedRows()
}
