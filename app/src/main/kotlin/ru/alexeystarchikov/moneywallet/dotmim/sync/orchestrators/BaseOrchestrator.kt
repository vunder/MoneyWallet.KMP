package ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators

import android.database.Cursor
import ru.alexeystarchikov.moneywallet.dotmim.sync.*
import ru.alexeystarchikov.moneywallet.dotmim.sync.batch.BatchInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbScopeBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbTableBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbTriggerType
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncProvision
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncType
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncWay
import ru.alexeystarchikov.moneywallet.dotmim.sync.manager.DbRelationDefinition
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesApplied
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.MessageApplyChanges
import ru.alexeystarchikov.moneywallet.dotmim.sync.parameter.SyncParameters
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ScopeInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ServerScopeInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.*
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SetupTable
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup
import ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite.CursorHelper.getValue
import java.io.File
import java.util.*
import kotlin.collections.ArrayList
import kotlin.collections.HashSet
import kotlin.io.path.Path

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

    fun getTableBuilder(tableDescription: SyncTable, setup: SyncSetup) =
            this.provider.getTableBuilder(tableDescription, setup)

    fun provision(schema: SyncSet, provision: EnumSet<SyncProvision>, overwrite: Boolean = false): SyncSet =
            internalProvision(getContext(), overwrite, schema, provision)

    fun internalProvision(ctx: SyncContext, overwrite: Boolean, schema: SyncSet, provision: EnumSet<SyncProvision>): SyncSet {
        val builder = this.provider.getDatabaseBuilder()

        builder.ensureDatabase()

        var localSchema = schema
        if (localSchema.hasTables && !localSchema.hasColumns)
            localSchema = internalGetSchema(ctx)

        val scopeBuilder = getScopeBuilder(options.scopeInfoTableName)

        // Shoudl we create scope
        if (provision.contains(SyncProvision.ClientScope)) {
            val exists = scopeBuilder.existsScopeInfoTable()

            if (!exists)
                scopeBuilder.createScopeInfoTable()
        }

        // Sorting tables based on dependencies between them
        val schemaTables = schema.tables
                .sortByDependencies({ tab: SyncTable -> tab.getRelations().map { r -> r.getParentTable() }.filterNotNull() })

        for (schemaTable in schemaTables) {
            val tableBuilder = this.getTableBuilder(schemaTable, this.setup)

            if (provision.contains(SyncProvision.Table)) {
                val tableExistst = this.internalExistsTable(ctx, tableBuilder)

                if (!tableExistst)
                    this.internalCreateTable(ctx, tableBuilder)
            }

            if (provision.contains(SyncProvision.TrackingTable)) {
                val trackingTableExistst = this.internalExistsTrackingTable(ctx, tableBuilder)

                if (!trackingTableExistst)
                    this.internalCreateTrackingTable(ctx, tableBuilder)
            }

            if (provision.contains(SyncProvision.Triggers))
                this.internalCreateTriggers(ctx, overwrite, tableBuilder)
        }

        return localSchema
    }

    /**
     * Check if the orchestrator database is outdated
     */
    fun isOutDated(clientScopeInfo: ScopeInfo, serverScopeInfo: ServerScopeInfo): Boolean {
        if (this.startTime == null)
            this.startTime = Calendar.getInstance(Locale.getDefault()).timeInMillis

        var isOutdated = false

        // Get context or create a new one
        val ctx = this.getContext()

        // if we have a new client, obviously the last server sync is < to server stored last clean up (means OutDated !)
        // so far we return directly false
        if (clientScopeInfo.isNewScope)
            return false

        // Check if the provider is not outdated
        // We can have negative value where we want to compare anyway
        if (clientScopeInfo.lastServerSyncTimestamp != 0L || serverScopeInfo.lastCleanupTimestamp != 0L)
            isOutdated = clientScopeInfo.lastServerSyncTimestamp!! < serverScopeInfo.lastCleanupTimestamp

        // Get a chance to make the sync even if it's outdated
//        if (isOutdated)
//        {
//            var outdatedArgs = new OutdatedArgs(ctx, clientScopeInfo, serverScopeInfo);
//
//            // Interceptor
//            await this.InterceptAsync(outdatedArgs, cancellationToken).ConfigureAwait(false);
//
//            if (outdatedArgs.Action != OutdatedAction.Rollback)
//                ctx.SyncType = outdatedArgs.Action == OutdatedAction.Reinitialize ? SyncType.Reinitialize : SyncType.ReinitializeWithUpload;
//
//            if (outdatedArgs.Action == OutdatedAction.Rollback)
//                throw new OutOfDateException(clientScopeInfo.LastServerSyncTimestamp, serverScopeInfo.LastCleanupTimestamp);
//        }

        return isOutdated;
    }

    protected fun internalGetSchema(context: SyncContext): SyncSet {
        val schema = SyncSet(SyncTables(), SyncRelations(), SyncFilters()).apply {
            tables.schema = this
            relations.schema = this
            filters.schema = this
        }
        this.setup.filters.forEach { schema.filters.add(it) }
        val relations = ArrayList<DbRelationDefinition>(20)
        this.setup.tables.forEach { setupTable ->
            val (syncTable, tableRelations) = internalGetTableSchema(context, setupTable)
            // Add this table to schema
            schema.tables.add(syncTable)
            // Since we are not sure of the order of reading tables
            // create a tmp relations list
            relations.addAll(tableRelations)
        }

        // Parse and affect relations to schema
        setRelations(relations, schema)

        // Ensure all objects have correct relations to schema
        schema.ensureSchema()

        return schema
    }

    internal fun internalMigration(context: SyncContext, schema: SyncSet, oldSetup: SyncSetup, newSetup: SyncSetup) {
        throw NotImplementedError("Migration not implemented")
    }

    internal fun internalGetClientScope(ctx: SyncContext, scopeName: String, scopeBuilder: DbScopeBuilder): ScopeInfo {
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

    internal fun internalSaveScope(scope: ScopeInfo, scopeBuilder: DbScopeBuilder): ScopeInfo {
        val scopeExists = scopeBuilder.existsScopeInfo(scope.id)
        return if (scopeExists)
            scopeBuilder.updateScope(scope)
        else
            scopeBuilder.insertScope(scope)
    }

    private fun internalGetTableSchema(context: SyncContext, setupTable: SetupTable): Pair<SyncTable, List<DbRelationDefinition>> {
        val syncTable = this.provider.getDatabaseBuilder().ensureTable(setupTable.tableName, setupTable.schemaName)

        val tableBuilder = getTableBuilder(syncTable, this.setup)

        val exists = internalExistsTable(context, tableBuilder)

        if (!exists)
            throw MissingTableException(if (setupTable.schemaName.isBlank()) setupTable.tableName else "${setupTable.schemaName}.${setupTable.tableName}")

        // get columns list
        val lstColumns = tableBuilder.getColumns()

        // Validate the column list and get the dmTable configuration object.
        fillSyncTableWithColumns(setupTable, syncTable, lstColumns)

        // Check primary Keys
        setPrimaryKeys(syncTable, tableBuilder)

        // get all relations
        val tableRelations = tableBuilder.getRelations()

        return Pair(syncTable, tableRelations)
    }

    private fun internalExistsTable(ctx: SyncContext, tableBuilder: DbTableBuilder): Boolean =
            tableBuilder.existsTable()

    private fun fillSyncTableWithColumns(setupTable: SetupTable, schemaTable: SyncTable, columns: List<SyncColumn>) {
        schemaTable.originalProvider = this.provider.getProviderTypeName()
        schemaTable.syncDirection = setupTable.syncDirection

        var ordinal = 0

        // Eventually, do not raise exception here, just we don't have any columns
        if (columns.isEmpty())
            return

        // Delete all existing columns
        if (schemaTable.primaryKeys.isNotEmpty())
            schemaTable.primaryKeys.clear()

        if (schemaTable.columns!!.isNotEmpty())
            schemaTable.columns!!.clear()


        val lstColumns: List<SyncColumn>

        // Validate columns list from setup table if any
        if (setupTable.columns.isNotEmpty()) {
            lstColumns = ArrayList<SyncColumn>()

            for (setupColumn in setupTable.columns) {
                // Check if the columns list contains the column name we specified in the setup
                val column = columns.firstOrNull { c -> c.columnName.equals(setupColumn, true) }

                if (column == null)
                    throw MissingColumnException(setupColumn, schemaTable.tableName)
                else
                    lstColumns.add(column)
            }
        } else {
            lstColumns = columns
        }


        for (column in lstColumns.sortedBy { c -> c.ordinal }) {
            // First of all validate if the column is currently supported
            if (!this.provider.getMetadata().isValid(column))
                throw UnsupportedColumnTypeException(column.columnName, column.originalTypeName, this.provider.getProviderTypeName())

            val columnNameLower = column.columnName.toLowerCase(Locale.getDefault())
            if (columnNameLower == "sync_scope_name"
                    || columnNameLower == "scope_timestamp"
                    || columnNameLower == "scope_is_local"
                    || columnNameLower == "scope_last_sync"
                    || columnNameLower == "create_scope_id"
                    || columnNameLower == "update_scope_id"
                    || columnNameLower == "create_timestamp"
                    || columnNameLower == "update_timestamp"
                    || columnNameLower == "timestamp"
                    || columnNameLower == "sync_row_is_tombstone"
                    || columnNameLower == "last_change_datetime"
                    || columnNameLower == "sync_scope_name"
                    || columnNameLower == "sync_scope_name"
            )
                throw UnsupportedColumnTypeException(column.columnName, column.originalTypeName, this.provider.getProviderTypeName())

            // Validate max length
            column.maxLength = this.provider.getMetadata().validateMaxLength(column.originalTypeName, column.isUnsigned, column.isUnicode, column.maxLength)

            // Gets the datastore owner dbType (could be SqlDbtype, MySqlDbType, SqliteDbType, NpgsqlDbType & so on ...)
            val datastoreDbType = this.provider.getMetadata().validateOwnerDbType(column.originalTypeName, column.isUnsigned, column.isUnicode, column.maxLength)

            // once we have the datastore type, we can have the managed type
            var columnType = this.provider.getMetadata().validateType(datastoreDbType)

            // and the DbType
            column.dbType = this.provider.getMetadata().validateDbType(column.originalTypeName, column.isUnsigned, column.isUnicode, column.maxLength).value

            // Gets the owner dbtype (SqlDbType, OracleDbType, MySqlDbType, NpsqlDbType & so on ...)
            // Sqlite does not have it's own type, so it's DbType too
            column.originalDbType = datastoreDbType.toString()

            // Validate if column should be readonly
            column.isReadOnly = this.provider.getMetadata().validateIsReadonly(column)

            // set position ordinal
            column.ordinal = ordinal
            ordinal++

            // Validate the precision and scale properties
            if (this.provider.getMetadata().isNumericType(column.originalTypeName)) {
                if (this.provider.getMetadata().supportScale(column.originalTypeName)) {
                    val (p, s) = this.provider.getMetadata().validatePrecisionAndScale(column)
                    column.precision = p
                    column.precisionSpecified = true
                    column.scale = s
                    column.scaleSpecified = true
                } else {
                    column.precision = this.provider.getMetadata().validatePrecision(column)
                    column.precisionSpecified = true
                    column.scaleSpecified = false
                }

            }

            // if setup table has no columns, we add all columns from db
            // otherwise check if columns exist in the data source
            if (setupTable.columns.isEmpty() || setupTable.columns.contains(column.columnName))
                schemaTable.columns?.add(column)
            // If column does not allow null value and is not compute
            // We will not be able to insert a row, so raise an error
            else if (!column.allowDBNull && !column.isCompute && !column.isReadOnly && column.defaultValue.isNullOrBlank())
                throw Exception("Column ${column.columnName} is not part of your setup. But it seems this columns is mandatory in your data source.")
        }
    }

    private fun setPrimaryKeys(schemaTable: SyncTable, tableBuilder: DbTableBuilder) {
        val schemaPrimaryKeys = tableBuilder.getPrimaryKeys()
        if (schemaPrimaryKeys.isEmpty())
            throw MissingPrimaryKeyException(schemaTable.tableName)

        // Set the primary Key
        for (rowColumn in schemaPrimaryKeys.sortedBy { r -> r.ordinal }) {
            // Find the column in the schema columns
            val columnKey = schemaTable.columns!!.firstOrNull { sc -> sc.columnName.equals(rowColumn.columnName, true) }

            if (columnKey == null)
                throw MissingPrimaryKeyColumnException(rowColumn.columnName, schemaTable.tableName)

            schemaTable.primaryKeys.add(columnKey.columnName);
        }
    }

    /**
     * For all relations founded, create the SyncRelation and add it to schema
     */
    private fun setRelations(relations: List<DbRelationDefinition>, schema: SyncSet) {
        if (relations.isEmpty())
            return

        for (r in relations) {
            // Get table from the relation where we need to work on
            val schemaTable = schema.tables[r.tableName, r.schemaName]!!

            // get SchemaColumn from SchemaTable, based on the columns from relations
            val schemaColumns = r.columns
                    .sortedBy { kc -> kc.order }
                    .map { kc ->
                        val schemaColumn = schemaTable.columns!![kc.keyColumnName]

                        if (schemaColumn == null)
                            return@map null

                        return@map SyncColumnIdentifier(schemaColumn.columnName, schemaTable.tableName, schemaTable.schemaName)
                    }
                    .filterNotNull()
            //.toList()

            // if we don't find the column, maybe we just dont have this column in our setup def
            if (schemaColumns.isEmpty())
                continue

            // then Get the foreign table as well
            val foreignTable = schemaTable.schema!!.tables[r.referenceTableName, r.referenceSchemaName]

            // Since we can have a table with a foreign key but not the parent table
            // It's not a problem, just forget it
            if (foreignTable?.columns.isNullOrEmpty())
                continue

            val foreignColumns = r.columns
                    .sortedBy { kc -> kc.order }
                    .map { fc ->
                        val schemaColumn = foreignTable!!.columns!![fc.referenceColumnName]
                        if (schemaColumn == null)
                            return@map null
                        return@map SyncColumnIdentifier(schemaColumn.columnName, foreignTable.tableName, foreignTable.schemaName)
                    }
                    .filterNotNull()
            //.toList()

            if (foreignColumns.isEmpty())
                continue

            val schemaRelation = SyncRelation(r.foreignKey, ArrayList(schemaColumns), ArrayList(foreignColumns))

            schema.relations.add(schemaRelation)
        }
    }

    /**
     * Internal create table routine
     */
    private fun internalCreateTable(ctx: SyncContext, tableBuilder: DbTableBuilder): Boolean {
        if (tableBuilder.tableDescription.columns!!.isEmpty())
            throw MissingsColumnException(tableBuilder.tableDescription.getFullName())

        if (tableBuilder.tableDescription.primaryKeys.isEmpty())
            throw MissingPrimaryKeyException(tableBuilder.tableDescription.getFullName())

        tableBuilder.createTable()

        return true
    }

    private fun internalExistsTrackingTable(ctx: SyncContext, tableBuilder: DbTableBuilder): Boolean =
            tableBuilder.existsTrackingTable()

    private fun internalCreateTrackingTable(ctx: SyncContext, tableBuilder: DbTableBuilder): Boolean {
        if (tableBuilder.tableDescription.columns!!.isEmpty())
            throw  MissingsColumnException(tableBuilder.tableDescription.getFullName())

        if (tableBuilder.tableDescription.primaryKeys.isEmpty())
            throw  MissingPrimaryKeyException(tableBuilder.tableDescription.getFullName())

        return tableBuilder.createTrackingTable()
    }

    private fun internalCreateTriggers(ctx: SyncContext, overwrite: Boolean, tableBuilder: DbTableBuilder): Boolean {
        var hasCreatedAtLeastOneTrigger = false

        val listTriggerType = DbTriggerType.values()

        for (triggerType in listTriggerType) {
            val exists = tableBuilder.existsTrigger(triggerType)

            // Drop trigger if already exists
            if (exists && overwrite)
                tableBuilder.dropTrigger(triggerType)

            val shouldCreate = !exists || overwrite

            if (!shouldCreate)
                continue

            val hasBeenCreated = internalCreateTrigger(ctx, tableBuilder, triggerType)

            if (hasBeenCreated)
                hasCreatedAtLeastOneTrigger = true
        }

        return hasCreatedAtLeastOneTrigger
    }

    private fun internalCreateTrigger(ctx: SyncContext, tableBuilder: DbTableBuilder, triggerType: DbTriggerType): Boolean {
        if (tableBuilder.tableDescription.columns!!.isEmpty())
            throw  MissingsColumnException(tableBuilder.tableDescription.getFullName());

        if (tableBuilder.tableDescription.primaryKeys.isEmpty())
            throw  MissingPrimaryKeyException(tableBuilder.tableDescription.getFullName());

        tableBuilder.createTrigger(triggerType)

        return true
    }

    internal fun internalGetLocalTimestamp(): Long {
        val scopeBuilder = getScopeBuilder(this.options.scopeInfoTableName)
        return scopeBuilder.getLocalTimestamp()
    }

    /**
     * Get the correct Select changes command
     * Can be either
     * - SelectInitializedChanges              : All changes for first sync
     * - SelectChanges                         : All changes filtered by timestamp
     * - SelectInitializedChangesWithFilters   : All changes for first sync with filters
     * - SelectChangesWithFilters              : All changes filtered by timestamp with filters
     */
    protected fun getSelectChangesCursor(context: SyncContext, syncTable: SyncTable, setup: SyncSetup, isNew: Boolean, lastTimestamp: Long?): Cursor {
        val tableFilter: SyncFilter?

        val syncAdapter = this.getSyncAdapter(syncTable, setup)

        // Check if we have parameters specified

        val hasFilters = false//tableFilter != null

        // Sqlite does not have any filter, since he can't be server side
//        if (this.provider.canBeServerProvider)
//            tableFilter = syncTable.getFilter()

        // Determing the correct DbCommandType
        return when {
            isNew && hasFilters ->
                syncAdapter.getSelectInitializedChangesWithFilters()
            isNew && !hasFilters ->
                syncAdapter.getSelectInitializedChanges()
            !isNew && hasFilters ->
                syncAdapter.getSelectChangesWithFilters(lastTimestamp)
            else ->
                syncAdapter.getSelectChanges(lastTimestamp)
        }
    }

    /**
     * Create a new SyncRow from a dataReader.
     */
    internal fun createSyncRowFromReader(cursor: Cursor, table: SyncTable): SyncRow {
        // Create a new row, based on table structure
        val row = table.newRow()

        var isTombstone = false

        for (i in 0 until cursor.columnCount) {
            val columnName = cursor.getColumnName(i)

            // if we have the tombstone value, do not add it to the table
            if (columnName == "sync_row_is_tombstone") {
                isTombstone = cursor.getInt(i) > 0 // Convert.ToInt64(dataReader.GetValue(i)) > 0;
                continue;
            }
            if (columnName == "update_scope_id") {
                //var readerScopeId = dataReader.GetValue(i);

                //// if update_scope_id is null, so the row owner is the local database
                //// if update_scope_id is not null, the row owner is someone else
                //if (readerScopeId == DBNull.Value || readerScopeId == null)
                //    row.UpdateScopeId = localScopeId;
                //else if (SyncTypeConverter.TryConvertTo<Guid>(readerScopeId, out var updateScopeIdObject))
                //    row.UpdateScopeId = (Guid)updateScopeIdObject;
                //else
                //    throw new Exception("Impossible to parse row['update_scope_id']");

                continue;
            }

            val columnValue = cursor.getValue(i)

            row[columnName] = columnValue

        }

        //// during initialization, row["update_scope_id"] is not part of the data reader
        //// so we affect the local scope id owner manually
        //if (!row.UpdateScopeId.HasValue)
        //    row.UpdateScopeId = localScopeId;

        row.rowState = if (isTombstone) DataRowState.Deleted else DataRowState.Modified

        return row
    }

    /**
     * Get the provider sync adapter
     */
    fun getSyncAdapter(tableDescription: SyncTable, setup: SyncSetup): DbSyncAdapter {
        return this.provider.getSyncAdapter(tableDescription, setup);
    }

    internal fun internalApplyChanges(context: SyncContext, message: MessageApplyChanges): Pair<SyncContext, DatabaseChangesApplied> {
        val changesApplied = DatabaseChangesApplied()

        // Check if we have some data available
        val hasChanges = message.changes.hasData()

        // if we have changes or if we are in re init mode
        if (hasChanges || context.syncType != SyncType.Normal) {

            val schemaTables = message.schema.tables.sortByDependencies({ tab -> tab.getRelations().mapNotNull { r -> r.getParentTable() } })

            // Disable check constraints
            // Because Sqlite does not support "PRAGMA foreign_keys=OFF" Inside a transaction
            // Report this disabling constraints brefore opening a transaction
            if (message.disableConstraintsOnApplyChanges)
                schemaTables.forEach { table -> this.internalDisableConstraints(context, this.getSyncAdapter(table, message.setup)) }

            // -----------------------------------------------------
            // 0) Check if we are in a reinit mode (Check also SyncWay to be sure we don't reset tables on server, then check if we don't have already applied a snapshot)
            // -----------------------------------------------------
            if (context.syncWay == SyncWay.Download && context.syncType != SyncType.Normal && !message.snapshoteApplied)
                schemaTables.reversed().forEach { table -> this.internalResetTable(context, this.getSyncAdapter(table, message.setup)) }

            // Trying to change order (from deletes-upserts to upserts-deletes)
            // see https://github.com/Mimetis/Dotmim.Sync/discussions/453#discussioncomment-380530

            // -----------------------------------------------------
            // 1) Applying Inserts and Updates. Apply in table order
            // -----------------------------------------------------
            if (hasChanges)
                schemaTables.forEach { table -> this.internalApplyTableChanges(context, table, message, DataRowState.Modified, changesApplied) }

            // -----------------------------------------------------
            // 2) Applying Deletes. Do not apply deletes if we are in a new database
            // -----------------------------------------------------
            if (!message.isNew && hasChanges)
                schemaTables.reversed().forEach { table -> this.internalApplyTableChanges(context, table, message, DataRowState.Deleted, changesApplied) }

            // Re enable check constraints
            if (message.disableConstraintsOnApplyChanges)
                schemaTables.forEach { table -> this.internalEnableConstraints(context, this.getSyncAdapter(table, message.setup)) }
        }


        // Before cleaning, check if we are not applying changes from a snapshotdirectory
        var cleanFolder = message.cleanFolder

        if (cleanFolder)
            cleanFolder = this.internalCanCleanFolder(context, message.changes)

        // clear the changes because we don't need them anymore
        message.changes.clear(cleanFolder)

//        val databaseChangesAppliedArgs = DatabaseChangesAppliedArgs (context, changesApplied)
//        await this.InterceptAsync(databaseChangesAppliedArgs, cancellationToken).ConfigureAwait(false)
//        this.ReportProgress(context, progress, databaseChangesAppliedArgs)

        return Pair(context, changesApplied)
    }

    /**
     * Disabling all constraints on synced tables
     */
    internal fun internalDisableConstraints(context: SyncContext, syncAdapter: DbSyncAdapter) =
            syncAdapter.disableConstraints()

    /**
     * Enabling all constraints on synced tables
     */
    internal fun internalEnableConstraints(context: SyncContext, syncAdapter: DbSyncAdapter) =
            syncAdapter.enableConstraints()

    /**
     * Reset a table, deleting rows from table and tracking_table
     */
    internal fun internalResetTable(context: SyncContext, syncAdapter: DbSyncAdapter) =
            syncAdapter.reset()

    /**
     * Internal routine to clean tmp folders. MUST be compare also with Options.CleanFolder
     */
    internal fun internalCanCleanFolder(context: SyncContext, batchInfo: BatchInfo): Boolean {
        // if in memory, the batch file is not actually serialized on disk
        if (batchInfo.inMemory)
            return false

        val batchInfoDirectoryFullPath = File(batchInfo.getDirectoryFullPath())

        val (snapshotRootDirectory, snapshotNameDirectory) = this.getSnapshotDirectory()

        // if we don't have any snapshot configuration, we are sure that the current batchinfo is actually stored into a temp folder
        if (snapshotRootDirectory.isBlank())
            return true

        val snapInfo = File(snapshotRootDirectory, snapshotNameDirectory).absolutePath
        val snapshotDirectoryFullPath = File(snapInfo)

        // check if the batch dir IS NOT the snapshot directory
        val canCleanFolder = batchInfoDirectoryFullPath.absolutePath != snapshotDirectoryFullPath.absolutePath

        return canCleanFolder
    }

    /**
     *  Get a snapshot root directory name and folder directory name
     */
    fun getSnapshotDirectory(syncParameters: SyncParameters? = null): Pair<String, String> {
        // Get context or create a new one
        val ctx = this.getContext()

        // check parameters
        // If context has no parameters specified, and user specifies a parameter collection we switch them
        if ((ctx.parameters == null || ctx.parameters!!.size <= 0) && syncParameters != null && syncParameters.size > 0)
            ctx.parameters = syncParameters

        return this.internalGetSnapshotDirectory(ctx)
    }

    /**
     * Internal routine to get the snapshot root directory and batch directory name
     */
    internal fun internalGetSnapshotDirectory(context: SyncContext): Pair<String, String> {
        if (this.options.snapshotsDirectory.isBlank())
            return Pair("", "")

        // cleansing scope name
        val directoryScopeName = context.scopeName.filter { it.isLetterOrDigit() }

        val directoryFullPath = File(this.options.snapshotsDirectory, directoryScopeName).absolutePath

        val sb = StringBuilder()
        var underscore = ""

        if (context.parameters != null) {
            for (p in context.parameters!!.sortedBy { p -> p.name }) {
                val cleanValue = p.value.toString().filter { it.isLetterOrDigit() }
                val cleanName = p.name.filter { it.isLetterOrDigit() }

                sb.append("${underscore}${cleanName}_${cleanValue}")
                underscore = "_"
            }
        }

        var directoryName = sb.toString()
        directoryName = if (directoryName.isBlank()) "ALL" else directoryName

        return Pair(directoryFullPath, directoryName)
    }
}

/**
 * Sorts an enumeration based on dependency
 * @param dependencies dependencies
 * @param throwOnCycle if true throw exception if Cyclic dependency found
 * @param defaultCapacity default capacity of sorterd buffer
 */
private fun List<SyncTable>.sortByDependencies(
        dependencies: (SyncTable) -> List<SyncTable>,
        throwOnCycle: Boolean = false,
        //defaultCapacity: Int = 10
): List<SyncTable> {
    val defaultCapacity = this.size + 1
    val sorted = ArrayList<SyncTable>(defaultCapacity)
    val visited = HashSet<SyncTable>()

    for (item in this) {
        visit(item, visited, sorted, dependencies, throwOnCycle)
    }

    return sorted
}

private fun visit(
        item: SyncTable,
        visited: HashSet<SyncTable>,
        sorted: MutableList<SyncTable>,
        dependencies: (SyncTable) -> List<SyncTable>,
        throwOnCycle: Boolean
) {
    if (!visited.contains(item)) {
        visited.add(item);

        for (dep in dependencies.invoke(item))
            visit(dep, visited, sorted, dependencies, throwOnCycle);

        sorted.add(item);
    } else {
        if (throwOnCycle && !sorted.contains(item))
            throw Exception("Cyclic dependency found");
    }
}
