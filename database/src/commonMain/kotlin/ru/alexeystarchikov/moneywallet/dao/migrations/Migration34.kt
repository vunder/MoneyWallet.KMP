package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLITE_DATA_FLOAT
import androidx.sqlite.SQLITE_DATA_INTEGER
import androidx.sqlite.SQLITE_DATA_TEXT
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import ru.alexeystarchikov.moneywallet.models.SqlTableInfo
import kotlin.uuid.Uuid

/**
 * Recreate FTS tables to clean up them
 * During one of the update it could get duplicated data and as a result - doubling results during the search
 */
object Migration34 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(33, 34) {
        override fun doMigrate(connection: SQLiteConnection) {
            // Saving current triggers and indices
            val triggersAndIndices = connection.getSqlInfo()
            // Removing triggers and indices to avoid issues with
            Triggers.deleteAllTriggers(connection)
//            Indices.deleteAllIndices(connection)

            val ftsTables = connection.getTablesInfo().filter { it.name.endsWith("Fts") }
            ftsTables.forEach {
                connection.execSQL("DROP TABLE IF EXISTS `${it.name}`")
            }

            val tables = connection.getTablesInfo()
            updateTable(
                connection,
                tables.first { it.name == "Account" },
                "AccountID",
                "CurrencyCurrencyID"
            )
            updateTable(
                connection,
                tables.first { it.name == "AccountGroupPair" },
                "AccountGroupPairID",
                "ParentGroupAccountsGroupID",
                "AccountAccountID"
            )
            updateTable(connection, tables.first { it.name == "AccountsGroup" }, "AccountsGroupID")
            updateTable(connection, tables.first { it.name == "Budget" }, "BudgetID")
            updateTable(
                connection,
                tables.first { it.name == "BudgetAccount" },
                "BudgetAccountID",
                "ParentBudgetBudgetID",
                "AccountAccountID"
            )
            updateTable(
                connection,
                tables.first { it.name == "BudgetCategory" },
                "BudgetCategoryID",
                "ParentBudgetBudgetID",
                "CategoryCategoryID"
            )
            updateTable(
                connection,
                tables.first { it.name == "BudgetProject" },
                "BudgetProjectID",
                "ParentBudgetBudgetID",
                "ProjectProjectID"
            )
            updateTable(
                connection,
                tables.first { it.name == "BudgetReceiver" },
                "BudgetReceiverID",
                "ParentBudgetBudgetID",
                "ReceiverReceiverID"
            )
            updateTable(
                connection,
                tables.first { it.name == "BudgetTag" },
                "Id",
                "ParentBudgetId",
                "TagId"
            )
            updateTable(
                connection,
                tables.first { it.name == "Category" },
                "CategoryID",
                "ParentCategoryCategoryID"
            )
            updateTable(connection, tables.first { it.name == "Currency" }, "CurrencyID")
            updateTable(
                connection,
                tables.first { it.name == "CurrencyRate" },
                "RateID",
                "ParentCurrencyCurrencyID"
            )

            updateTable(connection, tables.first { it.name == "HistoryBudget" }, "Id", "BudgetId")
            updateTable(
                connection,
                tables.first { it.name == "HistoryBudgetAccount" },
                "Id",
                "HistoryBudgetId",
                "AccountId"
            )
            updateTable(
                connection,
                tables.first { it.name == "HistoryBudgetCategory" },
                "Id",
                "HistoryBudgetId",
                "CategoryId"
            )
            updateTable(
                connection,
                tables.first { it.name == "HistoryBudgetProject" },
                "Id",
                "HistoryBudgetId",
                "ProjectId"
            )
            updateTable(
                connection,
                tables.first { it.name == "HistoryBudgetReceiver" },
                "Id",
                "HistoryBudgetId",
                "ReceiverId"
            )
            updateTable(
                connection,
                tables.first { it.name == "HistoryBudgetTag" },
                "Id",
                "HistoryBudgetId",
                "TagId"
            )
            updateTable(
                connection,
                tables.first { it.name == "HistoryScheduledSplit" },
                "HistorySplitID",
                "ParentTransactionHistoryScheduleID",
                "CategoryCategoryID",
                "ProjectProjectID"
            )
            updateTable(
                connection,
                tables.first { it.name == "HistoryScheduledTag" },
                "Id",
                "TransactionId"
            )
            updateTable(
                connection,
                tables.first { it.name == "HistoryScheduledTransaction" },
                "HistoryScheduleID",
                "ParentScheduledTransactionID",
                "ExecutedTransactionId",
                "ReceiverReceiverID",
                "AccountAccountID",
                "CategoryCategoryID",
                "ProjectProjectID",
                "OtherTransactionHistoryScheduleID"
            )
            updateTable(connection, tables.first { it.name == "Option" }, "OptionID")
            updateTable(
                connection,
                tables.first { it.name == "Project" },
                "ProjectID",
                "ParentProjectProjectID"
            )
            updateTable(connection, tables.first { it.name == "Receiver" }, "ReceiverID")
            updateTable(
                connection,
                tables.first { it.name == "ScheduledSplit" },
                "SplitID",
                "ProjectProjectID",
                "CategoryCategoryID",
                "ParentTransactionScheduleID"
            )
            updateTable(
                connection,
                tables.first { it.name == "ScheduledTransaction" },
                "ScheduleID",
                "ReceiverReceiverID",
                "AccountAccountID",
                "CategoryCategoryID",
                "ProjectProjectID",
                "OtherTransactionScheduleID"
            )
            updateTable(
                connection,
                tables.first { it.name == "Split" },
                "SplitID",
                "ProjectProjectID",
                "CategoryCategoryID",
                "ParentTransactionTransactionID"
            )
            updateTable(
                connection,
                tables.first { it.name == "TagScheduledTransaction" },
                "Id",
                "TagId",
                "TransactionId"
            )
            updateTable(
                connection,
                tables.first { it.name == "TagTransaction" },
                "Id",
                "TagId",
                "TransactionId"
            )
            updateTable(connection, tables.first { it.name == "Tags" }, "Id")
            updateTable(
                connection,
                tables.first { it.name == "Transaction" },
                "TransactionID",
                "ReceiverReceiverID",
                "AccountAccountID",
                "CategoryCategoryID",
                "ProjectProjectID",
                "OtherTransactionTransactionID"
            )
            updateTable(
                connection,
                tables.first { it.name == "TransactionImage" },
                "TransactionImageID",
                "ParentTransactionTransactionID"
            )
            updateTable(
                connection,
                tables.first { it.name == "TransactionLocation" },
                "TransactionLocationID",
                "ParentTransactionTransactionID"
            )

            updateTrackingTables(connection)

            // Create and populate FTS5 virtual tables
            Fts.initialize(connection)
            // Creating triggers and indices
            Triggers.createTriggers(connection)
            Indices.createIndices(connection)

            // Recreating all triggers and indices
            val triggersAndIndicesToRecreate =
                triggersAndIndices.filter { !it.name.contains("_fts_") }
            triggersAndIndicesToRecreate.forEach {
                val sql = it.sql
                    .replace("CREATE TRIGGER", "CREATE TRIGGER IF NOT EXISTS")
                    .replace("CREATE INDEX", "CREATE INDEX IF NOT EXISTS")
                connection.execSQL(sql)
            }
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 21, 34)
        }

        private fun updateTable(
            connection: SQLiteConnection,
            table: SqlTableInfo,
            vararg uuidColumns: String
        ) {
            var createTableSql = table.sql
                .replace("`${table.tableName}`", "`${table.tableName}New`")
                .replace("[${table.tableName}]", "[${table.tableName}New]")
                .replace("CREATE TABLE ${table.tableName}(", "CREATE TABLE ${table.tableName}New(")
            uuidColumns.forEach {
                createTableSql =
                    createTableSql.replace("`$it` TEXT NOT NULL", "`$it` BLOB NOT NULL")
                createTableSql = createTableSql.replace("`$it` TEXT", "`$it` BLOB")
                createTableSql = createTableSql.replace(
                    "\"$it\" [text] COLLATE NOCASE",
                    "\"$it\" [blob] COLLATE NOCASE"
                )
                createTableSql = createTableSql.replace(
                    "[$it] [text] NULL COLLATE NOCASE",
                    "[$it] [blob] NULL COLLATE NOCASE"
                )
            }
            connection.execSQL(createTableSql)

            val columns = connection.tableColumns(table.tableName).filter { it.name != "UserId" }
            val columnNames = columns.map { it.name }
            val columnsString = columnNames.joinToString(", ") { "`${it}`" }
            val insertSql = "INSERT INTO `${table.tableName}New` ($columnsString) VALUES (${
                columnNames.joinToString(",") { "?" }
            })"
            connection.prepare(insertSql).use { insertStatement ->
                connection.prepare("SELECT $columnsString FROM `${table.tableName}`")
                    .use { selectStatement ->
                        val columnIndices =
                            columnNames.mapIndexed { index, name -> name to index }.toMap()
                        val columnsWithoutUuids = columnNames.filter { !uuidColumns.contains(it) }
                        var needRequestColumnTypes = true
                        lateinit var columnTypesWithoutUuids: Map<String, Int>
                        while (selectStatement.step()) {
                            if (needRequestColumnTypes) {
                                columnTypesWithoutUuids =
                                    columnsWithoutUuids.associateWith { name ->
                                        selectStatement.getColumnType(columnIndices[name]!!)
                                    }
                                needRequestColumnTypes = false
                            }
                            insertStatement.reset()
                            uuidColumns.forEach { string ->
                                val index = columnIndices[string]!!
                                if (selectStatement.isNull(index)) {
                                    insertStatement.bindNull(index + 1)
                                } else {
                                    val uuidString = selectStatement.getText(index)
                                    val uuidValue = Uuid.parse(uuidString)
                                    insertStatement.bindBlob(index + 1, uuidValue.toByteArray())
                                }
                            }
                            columnsWithoutUuids.forEach { columnName ->
                                val index = columnIndices[columnName]!!
                                if (selectStatement.isNull(index)) {
                                    insertStatement.bindNull(index + 1)
                                } else {
                                    when (columnTypesWithoutUuids[columnName]) {
                                        SQLITE_DATA_INTEGER -> insertStatement.bindInt(
                                            index + 1,
                                            selectStatement.getInt(index)
                                        )

                                        SQLITE_DATA_FLOAT -> insertStatement.bindFloat(
                                            index + 1,
                                            selectStatement.getFloat(index)
                                        )

                                        SQLITE_DATA_TEXT -> insertStatement.bindText(
                                            index + 1,
                                            selectStatement.getText(index)
                                        )
                                    }
                                }
                            }
                            insertStatement.step()
                        }
                    }

                connection.execSQL("DROP TABLE `${table.tableName}`")
                connection.execSQL("ALTER TABLE `${table.tableName}New` RENAME TO `${table.tableName}`")
            }
        }

        private fun updateTrackingTables(connection: SQLiteConnection) {
            val tables = connection.getTablesInfo()
            val scopeInfoTable = tables.firstOrNull { it.name == "scope_info" }
            if (scopeInfoTable != null) {
                updateTable(connection, scopeInfoTable, "sync_scope_id")
                var trackingTables = tables.filter { it.name.endsWith("_tracking") }
                trackingTables.forEach { table ->
                    val columns = connection.tableColumns(table.tableName)
                    updateTable(
                        connection,
                        table,
                        columns.first { it.isPK }.name,
                        "update_scope_id"
                    )
                }
            }
        }
    }
}
