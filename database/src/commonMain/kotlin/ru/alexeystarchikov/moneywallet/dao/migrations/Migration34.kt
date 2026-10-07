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

            // Recreating all triggers (including FTS ones, now that FTS tables exist again) and indices
            triggersAndIndices.forEach {
                try {
                    connection.execSQL(it.sql)
                } catch (_: Throwable) {
                }
            }

            createFtsTables(connection)
            populateFtsTables(connection)
            createTransactionFtsTable(connection)
            populateTransactionFtsTable(connection)
            createFtsTriggers(connection)
            createTransactionFtsTriggers(connection)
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
                DROP TABLE IF EXISTS _split_txt;
                DROP TABLE IF EXISTS _tag_txt;

                CREATE TEMP TABLE _split_txt AS
                SELECT s.ParentTransactionTransactionID AS tid,
                       group_concat(COALESCE(s.Memo,'') || ' ' || COALESCE(sc.FullName,'') || ' ' || COALESCE(sp.FullName,''), ' ') AS txt
                FROM Split s
                LEFT JOIN Category sc ON sc.CategoryID = s.CategoryCategoryID
                LEFT JOIN Project  sp ON sp.ProjectID  = s.ProjectProjectID
                GROUP BY s.ParentTransactionTransactionID;

                CREATE TEMP TABLE _tag_txt AS
                SELECT tt.TransactionId AS tid, group_concat(tg.Name, ' ') AS txt
                FROM TagTransaction tt JOIN Tags tg ON tg.Id = tt.TagId
                GROUP BY tt.TransactionId;

                CREATE UNIQUE INDEX _split_txt_i ON _split_txt(tid);
                CREATE UNIQUE INDEX _tag_txt_i   ON _tag_txt(tid);

                INSERT INTO TransactionFts(id, text)
                SELECT t.TransactionID,
                  COALESCE(t.Memo,'') || ' ' || COALESCE(t.Contact,'') || ' ' || COALESCE(t.Number,'') ||
                  ' ' || COALESCE(r.Name,'') || ' ' || COALESCE(c.FullName,'') || ' ' || COALESCE(p.FullName,'') ||
                  ' ' || COALESCE(a.Name,'') || ' ' || COALESCE(oa.Name,'') ||
                  ' ' || COALESCE(tg.txt,'') || ' ' || COALESCE(st.txt,'')
                FROM `Transaction` t
                LEFT JOIN Receiver r     ON r.ReceiverID     = t.ReceiverReceiverID
                LEFT JOIN Category c     ON c.CategoryID     = t.CategoryCategoryID
                LEFT JOIN Project p      ON p.ProjectID      = t.ProjectProjectID
                LEFT JOIN Account a      ON a.AccountID      = t.AccountAccountID
                LEFT JOIN `Transaction` ot ON ot.TransactionID = t.OtherTransactionTransactionID
                LEFT JOIN Account oa     ON oa.AccountID     = ot.AccountAccountID
                LEFT JOIN _tag_txt tg    ON tg.tid = t.TransactionID
                LEFT JOIN _split_txt st  ON st.tid = t.TransactionID;

                DROP TABLE _split_txt;
                DROP TABLE _tag_txt;
                """.trimIndent()
            )
        }

        private fun createFtsTriggers(connection: SQLiteConnection) {
            // Account
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS account_fts_insert AFTER INSERT ON Account BEGIN INSERT INTO AccountFts(id, Name) VALUES(new.AccountID, new.Name); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS account_fts_update AFTER UPDATE ON Account BEGIN DELETE FROM AccountFts WHERE id = old.AccountID; INSERT INTO AccountFts(id, Name) VALUES(new.AccountID, new.Name); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS account_fts_delete AFTER DELETE ON Account BEGIN DELETE FROM AccountFts WHERE id = old.AccountID; END")
            // Receiver
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS receiver_fts_insert AFTER INSERT ON Receiver BEGIN INSERT INTO ReceiverFts(id, Name) VALUES(new.ReceiverID, new.Name); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS receiver_fts_update AFTER UPDATE ON Receiver BEGIN DELETE FROM ReceiverFts WHERE id = old.ReceiverID; INSERT INTO ReceiverFts(id, Name) VALUES(new.ReceiverID, new.Name); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS receiver_fts_delete AFTER DELETE ON Receiver BEGIN DELETE FROM ReceiverFts WHERE id = old.ReceiverID; END")
            // Tag
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS tag_fts_insert AFTER INSERT ON Tags BEGIN INSERT INTO TagFts(id, Name) VALUES(new.Id, new.Name); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS tag_fts_update AFTER UPDATE ON Tags BEGIN DELETE FROM TagFts WHERE id = old.Id; INSERT INTO TagFts(id, Name) VALUES(new.Id, new.Name); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS tag_fts_delete AFTER DELETE ON Tags BEGIN DELETE FROM TagFts WHERE id = old.Id; END")
            // Category
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS category_fts_insert AFTER INSERT ON Category BEGIN INSERT INTO CategoryFts(id, FullName) VALUES(new.CategoryID, COALESCE(new.FullName, new.Name)); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS category_fts_update AFTER UPDATE ON Category BEGIN DELETE FROM CategoryFts WHERE id = old.CategoryID; INSERT INTO CategoryFts(id, FullName) VALUES(new.CategoryID, COALESCE(new.FullName, new.Name)); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS category_fts_delete AFTER DELETE ON Category BEGIN DELETE FROM CategoryFts WHERE id = old.CategoryID; END")
            // Project
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS project_fts_insert AFTER INSERT ON Project BEGIN INSERT INTO ProjectFts(id, FullName) VALUES(new.ProjectID, COALESCE(new.FullName, new.Name)); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS project_fts_update AFTER UPDATE ON Project BEGIN DELETE FROM ProjectFts WHERE id = old.ProjectID; INSERT INTO ProjectFts(id, FullName) VALUES(new.ProjectID, COALESCE(new.FullName, new.Name)); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS project_fts_delete AFTER DELETE ON Project BEGIN DELETE FROM ProjectFts WHERE id = old.ProjectID; END")
        }

        private fun createTransactionFtsTriggers(connection: SQLiteConnection) {
            val fromNew = txFtsTextFromNew()
            val fromT = txFtsTextFromT()

            // Transaction own row changes
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS transaction_fts_insert AFTER INSERT ON `Transaction` BEGIN DELETE FROM TransactionFts WHERE id=new.TransactionID; INSERT INTO TransactionFts(id,text) VALUES(new.TransactionID,$fromNew); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS transaction_fts_update AFTER UPDATE ON `Transaction` BEGIN DELETE FROM TransactionFts WHERE id=old.TransactionID; INSERT INTO TransactionFts(id,text) VALUES(new.TransactionID,$fromNew); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS transaction_fts_delete AFTER DELETE ON `Transaction` BEGIN DELETE FROM TransactionFts WHERE id=old.TransactionID; END")

            // Receiver name change → update all affected transactions
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS receiver_name_tx_fts_update AFTER UPDATE ON Receiver BEGIN DELETE FROM TransactionFts WHERE id IN (SELECT TransactionID FROM `Transaction` WHERE ReceiverReceiverID=new.ReceiverID); INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.ReceiverReceiverID=new.ReceiverID; END")

            // Account name change → update transactions using it as main or other account
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS account_name_tx_fts_update AFTER UPDATE ON Account BEGIN DELETE FROM TransactionFts WHERE id IN (SELECT TransactionID FROM `Transaction` WHERE AccountAccountID=new.AccountID); INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.AccountAccountID=new.AccountID; END")

            // Category FullName change → update all affected transactions
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS category_name_tx_fts_update AFTER UPDATE ON Category BEGIN DELETE FROM TransactionFts WHERE id IN (SELECT TransactionID FROM `Transaction` WHERE CategoryCategoryID=new.CategoryID UNION SELECT ParentTransactionTransactionID FROM Split WHERE CategoryCategoryID=new.CategoryID); INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.CategoryCategoryID=new.CategoryID OR t.TransactionID IN (SELECT ParentTransactionTransactionID FROM Split WHERE CategoryCategoryID=new.CategoryID); END")

            // Project FullName change → update all affected transactions
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS project_name_tx_fts_update AFTER UPDATE ON Project BEGIN DELETE FROM TransactionFts WHERE id IN (SELECT TransactionID FROM `Transaction` WHERE ProjectProjectID=new.ProjectID UNION SELECT ParentTransactionTransactionID FROM Split WHERE ProjectProjectID=new.ProjectID); INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.ProjectProjectID=new.ProjectID OR t.TransactionID IN (SELECT ParentTransactionTransactionID FROM Split WHERE ProjectProjectID=new.ProjectID); END")

            // Tag name change → update all transactions that have the tag
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS tag_name_tx_fts_update AFTER UPDATE ON Tags BEGIN DELETE FROM TransactionFts WHERE id IN (SELECT TransactionId FROM TagTransaction WHERE TagId=new.Id); INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t JOIN TagTransaction tt ON tt.TransactionId=t.TransactionID WHERE tt.TagId=new.Id; END")

            // Tag added to transaction
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS tag_transaction_tx_fts_insert AFTER INSERT ON TagTransaction BEGIN DELETE FROM TransactionFts WHERE id=new.TransactionId; INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.TransactionID=new.TransactionId; END")

            // Tag removed from transaction
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS tag_transaction_tx_fts_delete AFTER DELETE ON TagTransaction BEGIN DELETE FROM TransactionFts WHERE id=old.TransactionId; INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.TransactionID=old.TransactionId; END")

            // Split changes on transaction
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS split_tx_fts_insert AFTER INSERT ON Split BEGIN DELETE FROM TransactionFts WHERE id=new.ParentTransactionTransactionID; INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.TransactionID=new.ParentTransactionTransactionID; END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS split_tx_fts_update AFTER UPDATE ON Split BEGIN DELETE FROM TransactionFts WHERE id IN (old.ParentTransactionTransactionID, new.ParentTransactionTransactionID); INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.TransactionID IN (old.ParentTransactionTransactionID, new.ParentTransactionTransactionID); END")
            connection.execSQL("CREATE TRIGGER IF NOT EXISTS split_tx_fts_delete AFTER DELETE ON Split BEGIN DELETE FROM TransactionFts WHERE id=old.ParentTransactionTransactionID; INSERT INTO TransactionFts(id,text) SELECT t.TransactionID,$fromT FROM `Transaction` t WHERE t.TransactionID=old.ParentTransactionTransactionID; END")
        }

        private fun txFtsTextFromNew(): String =
            "COALESCE(new.Memo,'') || ' ' || COALESCE(new.Contact,'') || ' ' || COALESCE(new.Number,'') || " +
                    "' ' || COALESCE((SELECT r.Name FROM Receiver r WHERE r.ReceiverID=new.ReceiverReceiverID),'') || " +
                    "' ' || COALESCE((SELECT c.FullName FROM Category c WHERE c.CategoryID=new.CategoryCategoryID),'') || " +
                    "' ' || COALESCE((SELECT p.FullName FROM Project p WHERE p.ProjectID=new.ProjectProjectID),'') || " +
                    "' ' || COALESCE((SELECT a.Name FROM Account a WHERE a.AccountID=new.AccountAccountID),'') || " +
                    "' ' || COALESCE((SELECT oa.Name FROM Account oa JOIN `Transaction` ot ON oa.AccountID=ot.AccountAccountID WHERE ot.TransactionID=new.OtherTransactionTransactionID),'') || " +
                    "' ' || COALESCE((SELECT group_concat(tg.Name,' ') FROM Tags tg JOIN TagTransaction tt ON tt.TagId=tg.Id WHERE tt.TransactionId=new.TransactionID),'') || " +
                    "' ' || COALESCE((SELECT group_concat(COALESCE(s.Memo,'') || ' ' || COALESCE(sc.FullName,'') || ' ' || COALESCE(sp.FullName,''),' ') FROM Split s LEFT JOIN Category sc ON sc.CategoryID=s.CategoryCategoryID LEFT JOIN Project sp ON sp.ProjectID=s.ProjectProjectID WHERE s.ParentTransactionTransactionID=new.TransactionID),'')"

        private fun txFtsTextFromT(): String =
            "COALESCE(t.Memo,'') || ' ' || COALESCE(t.Contact,'') || ' ' || COALESCE(t.Number,'') || " +
                    "' ' || COALESCE((SELECT r.Name FROM Receiver r WHERE r.ReceiverID=t.ReceiverReceiverID),'') || " +
                    "' ' || COALESCE((SELECT c.FullName FROM Category c WHERE c.CategoryID=t.CategoryCategoryID),'') || " +
                    "' ' || COALESCE((SELECT p.FullName FROM Project p WHERE p.ProjectID=t.ProjectProjectID),'') || " +
                    "' ' || COALESCE((SELECT a.Name FROM Account a WHERE a.AccountID=t.AccountAccountID),'') || " +
                    "' ' || COALESCE((SELECT oa.Name FROM Account oa JOIN `Transaction` ot2 ON oa.AccountID=ot2.AccountAccountID WHERE ot2.TransactionID=t.OtherTransactionTransactionID),'') || " +
                    "' ' || COALESCE((SELECT group_concat(tg.Name,' ') FROM Tags tg JOIN TagTransaction tt2 ON tt2.TagId=tg.Id WHERE tt2.TransactionId=t.TransactionID),'') || " +
                    "' ' || COALESCE((SELECT group_concat(COALESCE(s.Memo,'') || ' ' || COALESCE(sc.FullName,'') || ' ' || COALESCE(sp.FullName,''),' ') FROM Split s LEFT JOIN Category sc ON sc.CategoryID=s.CategoryCategoryID LEFT JOIN Project sp ON sp.ProjectID=s.ProjectProjectID WHERE s.ParentTransactionTransactionID=t.TransactionID),'')"
    }
}
