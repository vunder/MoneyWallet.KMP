package ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite

import android.database.sqlite.SQLiteDatabase
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbTableBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.ParserName
import ru.alexeystarchikov.moneywallet.dotmim.sync.manager.DbRelationColumnDefinition
import ru.alexeystarchikov.moneywallet.dotmim.sync.manager.DbRelationDefinition
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncColumn
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncTable
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.DbType
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup
import java.util.*
import kotlin.collections.ArrayList
import kotlin.collections.HashMap

class SqliteTableBuilder(
        tableDescription: SyncTable,
        tableName: ParserName,
        trackingTableName: ParserName,
        setup: SyncSetup,
        private val database: SQLiteDatabase
) : DbTableBuilder(tableDescription, tableName, trackingTableName, setup) {
    override fun existsTable(): Boolean {
        val tbl = this.tableName.unquoted().toString()
        database.rawQuery("select count(name) from sqlite_master where name = ? AND type='table'", arrayOf(tbl)).use { cursor ->
            return cursor.moveToNext() && cursor.getInt(0) > 0
        }
    }

    override fun getColumns(): List<SyncColumn> {
        val columns = ArrayList<SyncColumn>()
        val columnsList = getColumnsForTable(this.tableName.unquoted().toString())

        val sqlDbMetadata = SqliteDbMetadata()
        for (c in columnsList.rows.sortedBy { r -> r["cid"] as Int }) {
            val typeName = c["type"].toString()
            val name = c["name"].toString()

            // Gets the datastore owner dbType
            // Gets the datastore owner dbType
            val datastoreDbType = sqlDbMetadata.validateOwnerDbType(typeName, isUnsigned = false, isUnicode = false, maxLength = 0) as SqliteType

            // once we have the datastore type, we can have the managed type

            // once we have the datastore type, we can have the managed type
            val columnType = sqlDbMetadata.validateType(datastoreDbType)

            val sColumn = SyncColumn(
                    name,
                    columnType
            )
            sColumn.originalDbType = datastoreDbType.toString()
            sColumn.ordinal = c["cid"] as Int
            sColumn.originalTypeName = c["type"].toString()
            sColumn.allowDBNull = c["notnull"] as Boolean
            sColumn.defaultValue = c["dflt_value"].toString()

            // No unsigned type in SQL Server

            // No unsigned type in SQL Server
            sColumn.isUnsigned = false

            columns.add(sColumn)
        }

        return columns
    }

    override fun getPrimaryKeys(): List<SyncColumn> {
        val unquotedTableName = this.tableName.unquoted().toString()
        val keys = SyncTable(unquotedTableName, "")
        database.rawQuery("SELECT * FROM pragma_table_info('${unquotedTableName}') where pk = 1;", null).use { cursor ->
            keys.load(cursor)
        }

        val lstKeys = ArrayList<SyncColumn>()

        for (key in keys.rows) {
            val keyColumn = SyncColumn.create<String>(key["name"] as String)
            keyColumn.ordinal = key["cid"] as Int
            lstKeys.add(keyColumn)
        }

        return lstKeys
    }

    override fun getRelations(): List<DbRelationDefinition> {
        val relations = ArrayList<DbRelationDefinition>()

        val unquotedTableName = this.tableName.unquoted().toString()
        val relationsTable = database.rawQuery("SELECT * FROM pragma_foreign_key_list('$unquotedTableName')", null).use { cursor ->
            SyncTable(unquotedTableName).apply {
                load(cursor)
            }
        }

        if (relationsTable.rows.isNotEmpty()) {
            for (fk in relationsTable.rows.groupBy { row ->
                GroupKey(
                        name = row["id"].toString(),
                        tableName = this.tableName.quoted().toString(),
                        referenceTableName = row["table"] as String
                )
            }) {
                val relationDefinition = DbRelationDefinition().apply {
                    foreignKey = fk.key.name
                    tableName = fk.key.tableName
                    referenceTableName = fk.key.referenceTableName
                }
                relationDefinition.columns.addAll(fk.value.map { dmRow ->
                    DbRelationColumnDefinition().apply {
                        keyColumnName = dmRow["from"].toString()
                        referenceColumnName = dmRow["to"].toString()
                        order = dmRow["seq"] as Int
                    }
                })

                relations.add(relationDefinition)
            }
        }

        return relations.sortedBy { t -> t.foreignKey }
    }

    override fun createTable() {
        val stringBuilder = StringBuilder("CREATE TABLE IF NOT EXISTS ${this.tableName.quoted()} (")
        var empty = ""
        stringBuilder.appendLine()
        for (column in this.tableDescription.columns!!) {
            val columnName = ParserName.parse(column).quoted().toString()

            val columnTypeString = this.tryGetOwnerDbTypeString(column.originalDbType, column.getDbType(), false, false, column.maxLength, this.tableDescription.originalProvider!!, SqliteSyncProvider.ProviderType)
            val columnPrecisionString = this.tryGetOwnerDbTypePrecision(column.originalDbType, column.getDbType(), false, false, column.maxLength, column.precision, column.scale, this.tableDescription.originalProvider!!, SqliteSyncProvider.ProviderType)
            val columnType = "$columnTypeString $columnPrecisionString";

            // check case
            var casesensitive = ""
            if (this.isTextType(column.getDbType())) {
                casesensitive = ""//SyncGlobalization.IsCaseSensitive() ? "" : "COLLATE NOCASE";

                //check if it's a primary key, then, even if it's case sensitive, we turn on case insensitive
//                if (SyncGlobalization.IsCaseSensitive())
//                {
//                    if (this.TableDescription.PrimaryKeys.Contains(column.ColumnName))
//                        casesensitive = "COLLATE NOCASE";
//                }
            }

            var identity = ""

            if (column.isAutoIncrement) {
                val (step, seed) = column.getAutoIncrementSeedAndStep()
                if (seed > 1 || step > 1)
                    throw Exception("NotSupportedException: can't establish a seed / step in Sqlite autoinc value")

                //identity = $"AUTOINCREMENT"
                // Actually no need to set AutoIncrement, if we insert a null value
                identity = ""
            }
            var nullString = if (column.allowDBNull) "NULL" else "NOT NULL"

            // if auto inc, don't specify NOT NULL option, since we need to insert a null value to make it auto inc.
            if (column.isAutoIncrement)
                nullString = ""
            // if it's a readonly column, it could be a computed column, so we need to allow null
            else if (column.isReadOnly)
                nullString = "NULL"

            stringBuilder.appendLine("\t${empty}${columnName} $columnType $identity $nullString $casesensitive")
            empty = ","
        }
        stringBuilder.append("\t,PRIMARY KEY (")
        for (i in 0 until this.tableDescription.primaryKeys.size) {
            val pkColumn = this.tableDescription.primaryKeys[i]
            val quotedColumnName = ParserName.parse(pkColumn).quoted().toString()

            stringBuilder.append(quotedColumnName)

            if (i < this.tableDescription.primaryKeys.size - 1)
                stringBuilder.append(", ")
        }
        stringBuilder.append(")")

        // Constraints
        for (constraint in this.tableDescription.getRelations()) {
            // Don't want foreign key on same table since it could be a problem on first
            // sync. We are not sure that parent row will be inserted in first position
            if (constraint.getParentTable()!!.equalsByName(constraint.getTable()))
                continue

            val parentTable = constraint.getParentTable()!!
            val parentTableName = ParserName.parse(parentTable.tableName).quoted().toString()

            stringBuilder.appendLine()
            stringBuilder.append("\tFOREIGN KEY (")
            empty = ""
            for (column in constraint.keys) {
                val columnName = ParserName.parse(column.columnName).quoted().toString()
                stringBuilder.append("$empty $columnName")
                empty = ", "
            }
            stringBuilder.append(") ")
            stringBuilder.append("REFERENCES $parentTableName(")
            empty = ""
            for (column in constraint.parentKeys) {
                val columnName = ParserName.parse(column.columnName).quoted().toString()
                stringBuilder.append("$empty $columnName")
                empty = ", "
            }
            stringBuilder.appendLine(" )")
        }
        stringBuilder.append(")")
        val createTableCommandString = stringBuilder.toString()

        database.execSQL(createTableCommandString)
    }

    private data class GroupKey(
            val name: String,
            val tableName: String,
            val referenceTableName: String
    )

    private fun getColumnsForTable(unquotedTableName: String): SyncTable {
        val commandColumn = "SELECT * FROM pragma_table_info('$unquotedTableName');"
        val syncTable = SyncTable(unquotedTableName, "")
        database.rawQuery(commandColumn, null).use { cursor -> syncTable.load(cursor) }
        return syncTable
    }

    private fun isTextType(dbType: DbType): Boolean =
            dbType == DbType.AnsiString || dbType == DbType.AnsiStringFixedLength ||
                    dbType == DbType.String || dbType == DbType.StringFixedLength ||
                    dbType == DbType.Xml

    private fun tryGetOwnerDbTypeString(originalDbType: String, fallbackDbType: DbType, isUnsigned: Boolean,
                                        isUnicode: Boolean, maxLength: Int, fromProviderType: String, ownerProviderType: String): String {
        // We MUST check if we are from the same provider (if it's mysql or oracle, we fallback on dbtype
        if (originalDbType.isNotBlank() && fromProviderType == ownerProviderType) {
            val ownedDbType = validateOwnerDbType(originalDbType, isUnsigned, isUnicode, maxLength)
            return getStringFromOwnerDbType(DbType.values()[ownedDbType.ordinal])
        }

        // if it's not the same provider, fallback on DbType instead.
        return getStringFromDbType(fallbackDbType)
    }

    private fun tryGetOwnerDbTypePrecision(originalDbType: String, fallbackDbType: DbType, isUnsigned: Boolean,
                                           isUnicode: Boolean, maxLength: Int, precision: Byte, scale: Byte, fromProviderType: String, ownerProviderType: String): String {
        // We MUST check if we are from the same provider (if it's mysql or oracle, we fallback on dbtype
        if (originalDbType.isNotBlank() && fromProviderType == ownerProviderType) {
            val ownedDbType = validateOwnerDbType(originalDbType, isUnsigned, isUnicode, maxLength)
            return getPrecisionStringFromOwnerDbType(ownedDbType, maxLength, precision, scale)
        }

        // if it's not the same provider, fallback on DbType instead.
        return getPrecisionStringFromDbType(fallbackDbType, maxLength, precision, scale)
    }

    private fun getStringFromDbType(dbType: DbType): String =
            when (dbType) {
                DbType.AnsiString,
                DbType.AnsiStringFixedLength,
                DbType.String,
                DbType.StringFixedLength,
                DbType.Xml,
                DbType.Time,
                DbType.DateTimeOffset ->
                    "text"
                DbType.Guid,
                DbType.Binary,
                DbType.Object ->
                    "blob"
                DbType.Boolean,
                DbType.Byte,
                DbType.Int16,
                DbType.Int32,
                DbType.UInt16,
                DbType.Int64,
                DbType.UInt32,
                DbType.UInt64,
                DbType.SByte ->
                    "integer"
                DbType.Date,
                DbType.DateTime,
                DbType.DateTime2 ->
                    "datetime"
                DbType.Decimal,
                DbType.Double,
                DbType.Single,
                DbType.Currency,
                DbType.VarNumeric ->
                    "real"
                else ->
                    throw  Exception("this DbType ${dbType} is not supported")
            }

    private fun getStringFromOwnerDbType(ownerType: Any): String =
            this.getStringFromDbType(ownerType as DbType)

    private fun validateOwnerDbType(typeName: String, isUnsigned: Boolean, isUnicode: Boolean, maxLength: Int): SqliteType {
        var tn = typeName
        if (tn.contains("("))
            tn = tn.substring(0, tn.indexOf("("));

        when (tn.toLowerCase(Locale.getDefault())) {
            "bit",
            "integer",
            "bigint" ->
                return SqliteType.Integer
            "numeric",
            "decimal",
            "real" ->
                return SqliteType.Real
            "blob",
            "image" ->
                return SqliteType.Blob
            "datetime",
            "text" ->
                return SqliteType.Text

        }
        throw Exception("this type name $typeName is not supported")
    }

    private fun getPrecisionStringFromDbType(dbType: Any, maxLength: Int, precision: Byte, scale: Byte): String =
            ""

    private fun getPrecisionStringFromOwnerDbType(dbType: Any, maxLength: Int, precision: Byte, scale: Byte): String = getPrecisionStringFromDbType(dbType as DbType, maxLength, precision, scale)
}
