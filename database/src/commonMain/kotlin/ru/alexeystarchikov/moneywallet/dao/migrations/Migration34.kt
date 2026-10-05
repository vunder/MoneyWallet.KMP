package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import ru.alexeystarchikov.moneywallet.models.SqlTableInfo

/**
 * Recreate FTS tables to clean up them
 * During one of the update it could get duplicated data and as a result - doubling results during the search
 */
object Migration34 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(33, 34) {
        override fun doMigrate(connection: SQLiteConnection) {
            // Saving current triggers and indices
            val triggersAndIndices = connection.getSqlInfo()
            // Removing triggers to avoid issues with
            triggersAndIndices
                .filter { it.type == "trigger" }
                .forEach {
                    connection.execSQL("DROP TRIGGER IF EXISTS `${it.name}`")
                }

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

            createFtsTables(connection)
            populateFtsTables(connection)
            createTransactionFtsTable(connection)
            populateTransactionFtsTable(connection)

            // Recreating all triggers (including FTS ones, now that FTS tables exist again) and indices
            triggersAndIndices.forEach {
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
                .replace("\"${table.tableName}\"", "\"${table.tableName}New\"")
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
            val valuesString = columnNames.joinToString(", ") {
                if (uuidColumns.contains(it))
                    "unhex(replace(`$it`, '-', ''))"
                else
                    "`${it}`"
            }
            val insertSql =
                "INSERT INTO `${table.tableName}New` ($columnsString) SELECT $valuesString FROM `${table.tableName}`"
            connection.execSQL(insertSql)
            connection.execSQL("DROP TABLE `${table.tableName}`")
            connection.execSQL("ALTER TABLE `${table.tableName}New` RENAME TO `${table.tableName}`")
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

        private val tokenizer = "tokenize='unicode61 remove_diacritics 2'"

        private fun createFtsTables(connection: SQLiteConnection) {
            connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS AccountFts USING fts5(id, Name, $tokenizer)")
            connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS ReceiverFts USING fts5(id, Name, $tokenizer)")
            connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS TagFts USING fts5(id, Name, $tokenizer)")
            connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS CategoryFts USING fts5(id, FullName, $tokenizer)")
            connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS ProjectFts USING fts5(id, FullName, $tokenizer)")
        }

        private fun populateFtsTables(connection: SQLiteConnection) {
            connection.execSQL("DELETE FROM AccountFts")
            connection.execSQL("DELETE FROM ReceiverFts")
            connection.execSQL("DELETE FROM TagFts")
            connection.execSQL("DELETE FROM CategoryFts")
            connection.execSQL("DELETE FROM ProjectFts")

            connection.execSQL("INSERT INTO AccountFts(id, Name) SELECT AccountID, Name FROM Account")
            connection.execSQL("INSERT INTO ReceiverFts(id, Name) SELECT ReceiverID, Name FROM Receiver")
            connection.execSQL("INSERT INTO TagFts(id, Name) SELECT Id, Name FROM Tags")
            connection.execSQL("INSERT INTO CategoryFts(id, FullName) SELECT CategoryID, COALESCE(FullName, Name) FROM Category")
            connection.execSQL("INSERT INTO ProjectFts(id, FullName) SELECT ProjectID, COALESCE(FullName, Name) FROM Project")
        }

        private fun createTransactionFtsTable(connection: SQLiteConnection) {
            connection.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS TransactionFts USING fts5(id, text, $tokenizer)")
        }

        private fun populateTransactionFtsTable(connection: SQLiteConnection) {
            connection.execSQL("DELETE FROM TransactionFts")
            connection.execSQL(
                """
            INSERT INTO TransactionFts(id, text)
            SELECT t.TransactionID,
              COALESCE(t.Memo,'') || ' ' || COALESCE(t.Contact,'') || ' ' || COALESCE(t.Number,'') ||
              ' ' || COALESCE(r.Name,'') ||
              ' ' || COALESCE(c.FullName,'') ||
              ' ' || COALESCE(p.FullName,'') ||
              ' ' || COALESCE(a.Name,'') ||
              ' ' || COALESCE(oa.Name,'') ||
              ' ' || COALESCE((SELECT group_concat(tg.Name,' ') FROM Tags tg JOIN TagTransaction tt ON tt.TagId=tg.Id WHERE tt.TransactionId=t.TransactionID),'') ||
              ' ' || COALESCE((
                SELECT group_concat(
                    COALESCE(s.Memo,'') || ' ' || COALESCE(sc.FullName,'') || ' ' || COALESCE(sp.FullName,''),
                    ' '
                )
                FROM Split s
                LEFT JOIN Category sc ON sc.CategoryID=s.CategoryCategoryID
                LEFT JOIN Project sp ON sp.ProjectID=s.ProjectProjectID
                WHERE s.ParentTransactionTransactionID=t.TransactionID
              ),'')
            FROM `Transaction` t
            LEFT JOIN Receiver r ON r.ReceiverID=t.ReceiverReceiverID
            LEFT JOIN Category c ON c.CategoryID=t.CategoryCategoryID
            LEFT JOIN Project p ON p.ProjectID=t.ProjectProjectID
            LEFT JOIN Account a ON a.AccountID=t.AccountAccountID
            LEFT JOIN `Transaction` ot ON ot.TransactionID=t.OtherTransactionTransactionID
            LEFT JOIN Account oa ON oa.AccountID=ot.AccountAccountID
            """.trimIndent()
            )
        }
    }
}
