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
     * Generate an empty BatchInfo
     */
    private fun internalGetEmptyChanges(message: MessageGetChangesBatch): Pair<BatchInfo?, DatabaseChangesSelected?> {
        // Get config
        val isBatched = message.batchSize > 0

        // Create the batch info, in memory
        val batchInfo = BatchInfo(!isBatched, message.schema, message.batchDirectory)

        // Create a new empty in-memory batch info
        return Pair(batchInfo, DatabaseChangesSelected())
    }

    /**
     * Gets a batch of changes to synchronize when given batch size,
     * destination knowledge, and change data retriever parameters.
     * @return A @see DbSyncContext object that will be used to retrieve the modified data.
     */
    private fun internalGetChanges(context: SyncContext, message: MessageGetChangesBatch): Triple<SyncContext, BatchInfo?, DatabaseChangesSelected?> {
        // batch info containing changes
        var batchInfo: BatchInfo

        // Statistics about changes that are selected
        val changesSelected: DatabaseChangesSelected

        if (context.syncWay == SyncWay.Upload && context.syncType == SyncType.Reinitialize) {
            val (batch, changes) = this.internalGetEmptyChanges(message)
            return Triple(context, batch, changes)
        }

        // create local directory
        if (message.batchSize > 0 && message.batchDirectory.isNotBlank() && !File(message.batchDirectory).exists()) {
            File(message.batchDirectory).mkdir()
        }

        changesSelected = DatabaseChangesSelected()

        // numbers of batch files generated
        var batchIndex = 0

        // Check if we are in batch mode
        val isBatch = message.batchSize > 0

        // Create a batch info in memory (if !isBatch) or serialized on disk (if isBatch)
        // batchinfo generate a schema clone with scope columns if needed
        batchInfo = BatchInfo(!isBatch, message.schema, message.batchDirectory)

        // Clean SyncSet, we will add only tables we need in the batch info
        var changesSet = SyncSet()

        var cptSyncTable = 0
        val currentProgress = context.progressPercentage
        for (syncTable in message.schema.tables) {
            // tmp count of table for report progress pct
            cptSyncTable++

            // if we are in upload stage, so check if table is not download only
            if (context.syncWay == SyncWay.Upload && syncTable.syncDirection == SyncDirection.DownloadOnly)
                continue

            // if we are in download stage, so check if table is not download only
            if (context.syncWay == SyncWay.Download && syncTable.syncDirection == SyncDirection.UploadOnly)
                continue

            // Get Command
            //var selectIncrementalChangesCommand = this.getSelectChangesCommand(context, syncTable, message.setup, message.isNew)

            // Statistics
            val tableChangesSelected = TableChangesSelected(syncTable.tableName, syncTable.schemaName)

            // Create a chnages table with scope columns
            var changesSetTable = DbSyncAdapter.createChangesTable(message.schema.tables[syncTable.tableName, syncTable.schemaName]!!, changesSet)

            val cursor = this.getSelectChangesCursor(context, syncTable, message.setup, message.isNew, message.lastTimestamp)

            // memory size total
            var rowsMemorySize = 0.0

            while (cursor.moveToNext()) {
                // Create a row from dataReader
                val row = createSyncRowFromReader(cursor, changesSetTable)

                // Add the row to the changes set
                changesSetTable.rows.add(row)

                // Set the correct state to be applied
                if (row.rowState == DataRowState.Deleted)
                    tableChangesSelected.deletes++
                else if (row.rowState == DataRowState.Modified)
                    tableChangesSelected.upserts++

                // calculate row size if in batch mode
                if (isBatch) {
                    val fieldsSize = ContainerTable.getRowSizeFromDataRow(row.toArray())
                    val finalFieldSize = fieldsSize / 1024.0

                    if (finalFieldSize > message.batchSize)
                        throw RowOverSizedException(finalFieldSize.toString())

                    // Calculate the new memory size
                    rowsMemorySize += finalFieldSize

                    // Next line if we don't reach the batch size yet.
                    if (rowsMemorySize <= message.batchSize)
                        continue

                    // Check interceptor
//                    val batchTableChangesSelectedArgs = TableChangesSelectedArgs(context, changesSetTable, tableChangesSelected, connection, transaction)
//                    await this.InterceptAsync(batchTableChangesSelectedArgs, cancellationToken).ConfigureAwait(false)

                    // add changes to batchinfo
                    batchInfo.addChanges(changesSet, batchIndex, false, this)

                    // increment batch index
                    batchIndex++

                    // we know the datas are serialized here, so we can flush  the set
                    changesSet.clear()

                    // Recreate an empty ContainerSet and a ContainerTable
                    changesSet = SyncSet()

                    changesSetTable = DbSyncAdapter.createChangesTable(message.schema.tables[syncTable.tableName, syncTable.schemaName]!!, changesSet)

                    // Init the row memory size
                    rowsMemorySize = 0.0
                }
            }

            cursor.close()

            // We don't report progress if no table changes is empty, to limit verbosity
            if (tableChangesSelected.deletes > 0 || tableChangesSelected.upserts > 0)
                changesSelected.tableChangesSelected.add(tableChangesSelected)

            // even if no rows raise the interceptor
//            val tableChangesSelectedArgs = TableChangesSelectedArgs(context, changesSetTable, tableChangesSelected)
//            await this.InterceptAsync(tableChangesSelectedArgs, cancellationToken).ConfigureAwait(false)

            context.progressPercentage = currentProgress + (cptSyncTable * 0.2 / message.schema.tables.size)

            // only raise report progress if we have something
//            if (tableChangesSelectedArgs.TableChangesSelected.TotalChanges > 0)
//                this.ReportProgress(context, progress, tableChangesSelectedArgs)
        }

        // We are in batch mode, and we are at the last batchpart info
        // Even if we don't have rows inside, we return the changesSet, since it contains at least schema
        if (changesSet != null && changesSet.hasTables && changesSet.hasRows) {
            batchInfo.addChanges(changesSet, batchIndex, true, this)
        }

        //Set the total rows count contained in the batch info
        batchInfo.rowsCount = changesSelected.totalChangesSelected

        // Check the last index as the last batch
        batchInfo.ensureLastBatch()

        // Raise database changes selected
//        if (changesSelected.totalChangesSelected > 0 || changesSelected.totalChangesSelectedDeletes > 0 || changesSelected.totalChangesSelectedUpdates > 0)
//        {
//            val databaseChangesSelectedArgs =  DatabaseChangesSelectedArgs(context, message.lastTimestamp, batchInfo, changesSelected)
//            this.ReportProgress(context, progress, databaseChangesSelectedArgs)
//            await this.InterceptAsync(databaseChangesSelectedArgs, cancellationToken).ConfigureAwait(false)
//        }

        return Triple(context, batchInfo, changesSelected)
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
