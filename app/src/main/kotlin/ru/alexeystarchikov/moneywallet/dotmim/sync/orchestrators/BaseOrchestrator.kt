package ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators

import ru.alexeystarchikov.moneywallet.dotmim.sync.CoreProvider
import ru.alexeystarchikov.moneywallet.dotmim.sync.MissingTableException
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncOptions
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbScopeBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbTableBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncProvision
import ru.alexeystarchikov.moneywallet.dotmim.sync.manager.DbRelationDefinition
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.*
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SetupTable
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

    fun getTableBuilder(tableDescription: SyncTable, setup: SyncSetup) =
            this.provider.getTableBuilder(tableDescription, setup)

    fun provision(schema: SyncSet, provision: EnumSet<SyncProvision>, overwrite: Boolean = false): SyncSet =
            internalProvision(getContext(), schema, provision, overwrite)

    fun internalProvision(ctx: SyncContext, schema: SyncSet, provision: EnumSet<SyncProvision>, overwrite: Boolean = false): SyncSet {
        val builder = this.provider.getDatabaseBuilder()

        builder.ensureDatabase()

        var localSchema = schema
        if (localSchema.hasTables && !localSchema.hasColumns)
            localSchema = internalGetSchema(ctx)

        val scopeBuilder = getScopeBuilder(options.scopeInfoTableName)

        return localSchema
    }

    private fun internalGetSchema(context: SyncContext): SyncSet {
        val schema = SyncSet(SyncTables(), SyncRelations(), SyncFilters()).apply {
            tables.schema = this
            relations.schema = this
            filters.schema = this
        }
        this.setup.filters.forEach { schema.filters.add(it) }
        val relations = ArrayList<DbRelationDefinition>(20)
        this.setup.tables.forEach { setupTable ->
            internalGetTableSchema(context, setupTable)
            schema.tables.add()
        }

        return schema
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
            tableBuilder.getExistsTable()

    private fun fillSyncTableWithColumns(setupTable: SetupTable, schemaTable: SyncTable, columns: List<SyncColumn>) {
        schemaTable.originalProvider = this.provider.getProviderTypeName()
        schemaTable.syncDirection = setupTable.syncDirection

        var ordinal = 0

        // Eventually, do not raise exception here, just we don't have any columns
        if (columns == null || columns.Any() == false)
            return

        // Delete all existing columns
        if (schemaTable.primaryKeys.isNotEmpty())
            schemaTable.primaryKeys.clear()

        if (schemaTable.columns!!.isNotEmpty())
            schemaTable.columns!!.clear()


        IEnumerable<SyncColumn> lstColumns

        // Validate columns list from setup table if any
        if (setupTable.columns != null && setupTable.columns.Count > 1)
        {
            lstColumns = new List<SyncColumn>();

            foreach (var setupColumn in setupTable.Columns)
            {
                // Check if the columns list contains the column name we specified in the setup
                var column = columns.firstOrNull(c => c.ColumnName.Equals(setupColumn, SyncGlobalization.DataSourceStringComparison));

                if (column == null)
                    throw MissingColumnException(setupColumn, schemaTable.TableName);
                else
                ((List<SyncColumn>)lstColumns).Add(column);
            }
        }
        else
        {
            lstColumns = columns
        }


        foreach (var column in lstColumns.OrderBy(c => c.Ordinal))
        {
            // First of all validate if the column is currently supported
            if (!this.provider.GetMetadata().IsValid(column))
                throw UnsupportedColumnTypeException(column.ColumnName, column.OriginalTypeName, this.Provider.GetProviderTypeName());

            var columnNameLower = column.columnName.ToLowerInvariant();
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
                throw new UnsupportedColumnTypeException(column.ColumnName, column.OriginalTypeName, this.Provider.GetProviderTypeName());

            // Validate max length
            column.maxLength = this.provider.GetMetadata().ValidateMaxLength(column.OriginalTypeName, column.IsUnsigned, column.IsUnicode, column.MaxLength);

            // Gets the datastore owner dbType (could be SqlDbtype, MySqlDbType, SqliteDbType, NpgsqlDbType & so on ...)
            var datastoreDbType = this.provider.GetMetadata().ValidateOwnerDbType(column.OriginalTypeName, column.IsUnsigned, column.IsUnicode, column.MaxLength);

            // once we have the datastore type, we can have the managed type
            var columnType = this.provider.GetMetadata().ValidateType(datastoreDbType);

            // and the DbType
            column.DbType = (int)this.provider.GetMetadata().ValidateDbType(column.OriginalTypeName, column.IsUnsigned, column.IsUnicode, column.MaxLength);

            // Gets the owner dbtype (SqlDbType, OracleDbType, MySqlDbType, NpsqlDbType & so on ...)
            // Sqlite does not have it's own type, so it's DbType too
            column.OriginalDbType = datastoreDbType.ToString();

            // Validate if column should be readonly
            column.IsReadOnly = this.provider.GetMetadata().ValidateIsReadonly(column);

            // set position ordinal
            column.Ordinal = ordinal;
            ordinal++;

            // Validate the precision and scale properties
            if (this.provider.GetMetadata().IsNumericType(column.OriginalTypeName))
            {
                if (this.provider.GetMetadata().SupportScale(column.OriginalTypeName))
                {
                    var (p, s) = this.Provider.GetMetadata().ValidatePrecisionAndScale(column);
                    column.Precision = p;
                    column.PrecisionSpecified = true;
                    column.Scale = s;
                    column.ScaleSpecified = true;
                }
                else
                {
                    column.Precision = this.Provider.GetMetadata().ValidatePrecision(column);
                    column.PrecisionSpecified = true;
                    column.ScaleSpecified = false;
                }

            }

            // if setup table has no columns, we add all columns from db
            // otherwise check if columns exist in the data source
            if (setupTable.columns == null || setupTable.columns.isEmpty() || setupTable.columns.contains(column.columnName))
                schemaTable.columns.Add(column);
            // If column does not allow null value and is not compute
            // We will not be able to insert a row, so raise an error
            else if (!column.allowDBNull && !column.isCompute && !column.isReadOnly && string.IsNullOrEmpty(column.defaultValue))
                throw Exception("Column ${column.ColumnName} is not part of your setup. But it seems this columns is mandatory in your data source.");

        }
    }
}
