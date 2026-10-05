package ru.alexeystarchikov.moneywallet.dao.migrations

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import kotlinx.coroutines.runBlocking
import ru.alexeystarchikov.moneywallet.helpers.PreferenceMigration9
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Option
import kotlin.uuid.Uuid

/**
 * Change integer ids to uuid
 * Need to remove "primary id" column and replace it with "SyncId"
 */
object Migration12 {
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(11, 12) {
        override fun doMigrate(connection: SQLiteConnection) {
            removeTriggersAndIndices(connection)

            connection.execSQL("CREATE TABLE IF NOT EXISTS `IdReference` (`pk` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `TableName` TEXT NOT NULL, `Id` INTEGER NOT NULL, `SyncId` TEXT NOT NULL)")

            //Step 1. Updating foreign keys
            updateForeignKeys(connection)

            //Step 2. Updating primary keys
            updatePrimaryKeys(connection)

            //Step 3. Update Options table
            runBlocking {
                updateOptions(connection)
            }

            createIndices(connection)
            createTriggers(connection)
            connection.execSQL("CREATE INDEX IF NOT EXISTS `IdReference_TableNameAndIdIndex` ON `IdReference` (TableName, Id)")
        }

        override fun doUpdateVersion(connection: SQLiteConnection) {
            connection.updateDb(3, 0, 12)
        }

        private fun createIndices(db: SQLiteConnection) {
            //CurrencyRate
            db.execSQL("CREATE INDEX IF NOT EXISTS `CurrencyRateIndex` ON `CurrencyRate` (ParentCurrencyCurrencyID)")
            //Account
            db.execSQL("CREATE INDEX IF NOT EXISTS `AccountCurrencyIndex` ON `Account` (CurrencyCurrencyID)")
            //AccountGroupPair
            db.execSQL("CREATE INDEX IF NOT EXISTS `AccountGroupPairGroupIndex` ON `AccountGroupPair` (ParentGroupAccountsGroupID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `AccountGroupPairAccountIndex` ON `AccountGroupPair` (AccountAccountID)")
            //Category
            db.execSQL("CREATE INDEX IF NOT EXISTS `CategoryIndex` ON `Category` (ParentCategoryCategoryID)")
            //Project
            db.execSQL("CREATE INDEX IF NOT EXISTS `ProjectIndex` ON `Project` (ParentProjectProjectID)")
            //ScheduledTransaction
            db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionReceiverIndex` ON `ScheduledTransaction` (ReceiverReceiverID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionAccountIndex` ON `ScheduledTransaction` (AccountAccountID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionCategoryIndex` ON `ScheduledTransaction` (CategoryCategoryID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionProjectIndex` ON `ScheduledTransaction` (ProjectProjectID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionOtherTransactionIndex` ON `ScheduledTransaction` (OtherTransactionScheduleID)")
            //ScheduledSplit
            db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledSplitTransactionIndex` ON `ScheduledSplit` (ParentTransactionScheduleID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledSplitCategoryIndex` ON `ScheduledSplit` (CategoryCategoryID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledSplitProjectIndex` ON `ScheduledSplit` (ProjectProjectID)")
            //Transaction
            db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionReceiverIndex` ON `Transaction` (ReceiverReceiverID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionAccountIndex` ON `Transaction` (AccountAccountID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionCategoryIndex` ON `Transaction` (CategoryCategoryID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionProjectIndex` ON `Transaction` (ProjectProjectID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionOtherTransactionIndex` ON `Transaction` (OtherTransactionTransactionID)")
            //Split
            db.execSQL("CREATE INDEX IF NOT EXISTS `SplitTransactionIndex` ON `Split` (ParentTransactionTransactionID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `SplitCategoryIndex` ON `Split` (CategoryCategoryID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `SplitProjectIndex` ON `Split` (ProjectProjectID)")
            //TransactionImage
            db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionImageTransactionIndex` ON `TransactionImage` (ParentTransactionTransactionID)")
            //BudgetCategory
            db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetCategoryBudgetIndex` ON `BudgetCategory` (ParentBudgetBudgetID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetCategoryCategoryIndex` ON `BudgetCategory` (CategoryCategoryID)")
            //BudgetAccount
            db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetAccountBudgetIndex` ON `BudgetAccount` (ParentBudgetBudgetID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetAccountAccountIndex` ON `BudgetAccount` (AccountAccountID)")
            //BudgetProject
            db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetProjectBudgetIndex` ON `BudgetProject` (ParentBudgetBudgetID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetProjectProjectIndex` ON `BudgetProject` (ProjectProjectID)")
            //TagTransaction
            db.execSQL("CREATE INDEX IF NOT EXISTS `TagTransactionTagIndex` ON `TagTransaction` (TagId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `TagTransactionTransactionIndex` ON `TagTransaction` (TransactionId)")
            //Indices for "local ids"
            db.execSQL("CREATE INDEX IF NOT EXISTS `AccountIdIndex` ON `Account` (AccountID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `AccountGroupPairIdIndex` ON `AccountGroupPair` (AccountGroupPairID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `AccountsGroupIdIndex` ON `AccountsGroup` (AccountsGroupID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetIdIndex` ON `Budget` (BudgetID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetAccountIdIndex` ON `BudgetAccount` (BudgetAccountID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetCategoryIdIndex` ON `BudgetCategory` (BudgetCategoryID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetProjectIdIndex` ON `BudgetProject` (BudgetProjectID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `BudgetReceiverIdIndex` ON `BudgetReceiver` (BudgetReceiverID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `CategoryIdIndex` ON `Category` (CategoryID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `CurrencyIdIndex` ON `Currency` (CurrencyID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `CurrencyRateIdIndex` ON `CurrencyRate` (RateID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `HistoryScheduledSplitIdIndex` ON `HistoryScheduledSplit` (HistorySplitID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `HistoryScheduledTransactionIdIndex` ON `HistoryScheduledTransaction` (HistoryScheduleID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `OptionIdIndex` ON `Option` (OptionID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `ProjectIdIndex` ON `Project` (ProjectID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `ReceiverIdIndex` ON `Receiver` (ReceiverID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledSplitIdIndex` ON `ScheduledSplit` (SplitID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `ScheduledTransactionIdIndex` ON `ScheduledTransaction` (ScheduleID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `SplitIdIndex` ON `Split` (SplitID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `TagsIdIndex` ON `Tags` (Id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `TagTransactionIdIndex` ON `TagTransaction` (Id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionIdIndex` ON `Transaction` (TransactionID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionImageIdIndex` ON `TransactionImage` (TransactionImageID)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `TransactionLocationIdIndex` ON `TransactionLocation` (TransactionLocationID)")
        }

        private fun createTriggers(db: SQLiteConnection) {
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS delete_transaction BEFORE DELETE ON `Transaction` FOR EACH ROW " +
                        "BEGIN " +
                        "  DELETE FROM Split WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                        "  DELETE FROM TransactionImage WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                        "  DELETE FROM TransactionLocation WHERE ParentTransactionTransactionID=Old.TransactionID;" +
                        "  DELETE FROM TagTransaction WHERE TransactionId=Old.TransactionID;" +
                        "END;"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS delete_scheduledtransaction BEFORE DELETE ON ScheduledTransaction FOR EACH ROW " +
                        "BEGIN " +
                        "  DELETE FROM ScheduledSplit WHERE ParentTransactionScheduleID=Old.ScheduleID;" +
                        "END;"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS delete_budget BEFORE DELETE ON Budget FOR EACH ROW " +
                        "BEGIN " +
                        "  DELETE FROM BudgetCategory WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                        "  DELETE FROM BudgetAccount WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                        "  DELETE FROM BudgetProject WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                        "  DELETE FROM BudgetReceiver WHERE ParentBudgetBudgetID=Old.BudgetID;" +
                        "END;"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS delete_account BEFORE DELETE ON Account FOR EACH ROW " +
                        "BEGIN " +
                        "  DELETE FROM AccountGroupPair WHERE AccountAccountID=Old.AccountID;" +  //TODO: Reset accounts group balance update it
                        "  DELETE FROM BudgetAccount WHERE AccountAccountID=Old.AccountID;" +  //TODO: Reset budget balance to update it
                        //Delete transactions
                        "  DELETE FROM `Transaction` WHERE OtherTransactionTransactionID IN (SELECT TransactionID FROM `Transaction` as source WHERE source.AccountAccountID=Old.AccountID);" +
                        "  DELETE FROM `Transaction` WHERE AccountAccountID=Old.AccountID;" +  //Delete scheduled transactions
                        "  DELETE FROM ScheduledTransaction WHERE OtherTransactionScheduleID IN (SELECT ScheduleID FROM ScheduledTransaction as source WHERE source.AccountAccountID=Old.AccountID);" +
                        "  DELETE FROM ScheduledTransaction WHERE AccountAccountID=Old.AccountID;" +  //Delete history scheduled transactions
                        "  DELETE FROM HistoryScheduledTransaction WHERE OtherTransactionHistoryScheduleID IN (SELECT HistoryScheduleID FROM ScheduledTransaction as source WHERE source.AccountAccountID=Old.AccountID);" +
                        "  DELETE FROM HistoryScheduledTransaction WHERE AccountAccountID=Old.AccountID;" +
                        "END;"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS delete_accountsgroup BEFORE DELETE ON AccountsGroup FOR EACH ROW " +
                        "BEGIN " +
                        "  DELETE FROM AccountGroupPair WHERE ParentGroupAccountsGroupID=Old.AccountsGroupID;" +
                        "END;"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS delete_category BEFORE DELETE ON Category FOR EACH ROW " +
                        "BEGIN " +
                        "  UPDATE Category SET ParentCategoryCategoryID=Old.ParentCategoryCategoryID WHERE ParentCategoryCategoryID=Old.CategoryID;" +
                        "  DELETE FROM BudgetCategory WHERE CategoryCategoryID=Old.CategoryID;" +  //TODO: Reset budget balance to update it
                        "  UPDATE `Transaction` SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                        "  UPDATE Split SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                        "  UPDATE ScheduledTransaction SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                        "  UPDATE ScheduledSplit SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                        "  UPDATE HistoryScheduledTransaction SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                        "  UPDATE HistoryScheduledSplit SET CategoryCategoryID=Old.ParentCategoryCategoryID WHERE CategoryCategoryID=Old.CategoryID;" +
                        "END;"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS delete_project BEFORE DELETE ON Project FOR EACH ROW " +
                        "BEGIN " +
                        "  UPDATE Project SET ParentProjectProjectID=Old.ParentProjectProjectID WHERE ParentProjectProjectID=Old.ProjectID;" +
                        "  DELETE FROM BudgetProject WHERE ProjectProjectID=Old.ProjectID;" +  //TODO: Reset budget balance to update it
                        "  UPDATE `Transaction` SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                        "  UPDATE Split SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                        "  UPDATE ScheduledTransaction SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                        "  UPDATE ScheduledSplit SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                        "  UPDATE HistoryScheduledTransaction SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                        "  UPDATE HistoryScheduledSplit SET ProjectProjectID=Old.ParentProjectProjectID WHERE ProjectProjectID=Old.ProjectID;" +
                        "END;"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS delete_receiver BEFORE DELETE ON Receiver FOR EACH ROW " +
                        "BEGIN " +
                        "  UPDATE `Transaction` SET ReceiverReceiverID=NULL WHERE ReceiverReceiverID=Old.ReceiverID;" +
                        "  UPDATE ScheduledTransaction SET ReceiverReceiverID=NULL WHERE ReceiverReceiverID=Old.ReceiverID;" +
                        "  UPDATE HistoryScheduledTransaction SET ReceiverReceiverID=NULL WHERE ReceiverReceiverID=Old.ReceiverID;" +
                        "  DELETE FROM BudgetReceiver WHERE ReceiverReceiverID=Old.ReceiverID;" +
                        "END;"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS delete_tag BEFORE DELETE ON Tags FOR EACH ROW " +
                        "BEGIN " +
                        "  DELETE FROM TagTransaction WHERE TagId=Old.Id;" +
                        "END;"
            )

        }
    }

    private fun updateForeignKeys(connection: SQLiteConnection) {
        foreignKeyMigration(
            connection,
            false,
            "Account",
            ForeignKeyData("CurrencyCurrencyID", "Currency", "CurrencyID")
        )
        foreignKeyMigration(
            connection,
            false,
            "AccountGroupPair",
            ForeignKeyData(
                "ParentGroupAccountsGroupID",
                "AccountsGroup",
                "AccountsGroupID"
            ),
            ForeignKeyData(
                "AccountAccountID",
                "Account",
                "AccountID"
            )
        )
        foreignKeyMigration(
            connection,
            false,
            "BudgetAccount",
            ForeignKeyData(
                "ParentBudgetBudgetID",
                "Budget",
                "BudgetID"
            ),
            ForeignKeyData(
                "AccountAccountID",
                "Account",
                "AccountID"
            )
        )
        foreignKeyMigration(
            connection,
            false,
            "BudgetCategory",
            ForeignKeyData(
                "ParentBudgetBudgetID",
                "Budget",
                "BudgetID"
            ),
            ForeignKeyData(
                "CategoryCategoryID",
                "Category",
                "CategoryID"
            )
        )
        foreignKeyMigration(
            connection,
            false,
            "BudgetProject",
            ForeignKeyData(
                "ParentBudgetBudgetID",
                "Budget",
                "BudgetID"
            ),
            ForeignKeyData(
                "ProjectProjectID",
                "Project",
                "ProjectID"
            )
        )
        foreignKeyMigration(
            connection,
            false,
            "BudgetReceiver",
            ForeignKeyData(
                "ParentBudgetBudgetID",
                "Budget",
                "BudgetID"
            ),
            ForeignKeyData(
                "ReceiverReceiverID",
                "Receiver",
                "ReceiverID"
            )
        )
        foreignKeyMigration(
            connection,
            false,
            "Category",
            ForeignKeyData(
                "ParentCategoryCategoryID",
                "Category",
                "CategoryID"
            )
        )
        foreignKeyMigration(
            connection,
            false,
            "CurrencyRate",
            ForeignKeyData(
                "ParentCurrencyCurrencyID",
                "Currency",
                "CurrencyID"
            )
        )
        // removing splits without transaction
//        connection.execSQL(
//            "DELETE FROM HistoryScheduledSplit WHERE HistorySplitID IN (\n" +
//                    "SELECT HistorySplitID FROM HistoryScheduledSplit \n" +
//                    "LEFT JOIN `HistoryScheduledTransaction` ON `HistoryScheduledTransaction`.HistoryScheduleID=HistoryScheduledSplit.ParentTransactionHistoryScheduleID\n" +
//                    "WHERE HistoryScheduledTransaction.HistoryScheduleID IS NULL)"
//        )
        foreignKeyMigration(
            connection,
            true,
            "HistoryScheduledSplit",
            ForeignKeyData(
                "ParentTransactionHistoryScheduleID",
                "HistoryScheduledTransaction",
                "HistoryScheduleID"
            ),
            ForeignKeyData(
                "CategoryCategoryID",
                "Category",
                "CategoryID"
            ),
            ForeignKeyData(
                "ProjectProjectID",
                "Project",
                "ProjectID"
            )
        )
        foreignKeyMigration(
            connection,
            false,
            "HistoryScheduledTransaction",
            ForeignKeyData(
                "ParentScheduledTransactionID",
                "ScheduledTransaction",
                "ScheduleID",
                true
            ),
            ForeignKeyData(
                "ReceiverReceiverID",
                "Receiver",
                "ReceiverID"
            ),
            ForeignKeyData(
                "AccountAccountID",
                "Account",
                "AccountID",
                true
            ),
            ForeignKeyData(
                "CategoryCategoryID",
                "Category",
                "CategoryID"
            ),
            ForeignKeyData(
                "ProjectProjectID",
                "Project",
                "ProjectID"
            ),
            ForeignKeyData(
                "OtherTransactionHistoryScheduleID",
                "HistoryScheduledTransaction",
                "HistoryScheduleID"
            )
        )
        foreignKeyMigration(
            connection,
            false,
            "Project",
            ForeignKeyData(
                "ParentProjectProjectID",
                "Project",
                "ProjectID"
            )
        )
        // removing splits without transaction
//        connection.execSQL(
//            "DELETE FROM ScheduledSplit WHERE SplitID IN (\n" +
//                    "SELECT SplitID FROM ScheduledSplit \n" +
//                    "LEFT JOIN ScheduledTransaction ON ScheduledTransaction.ScheduleID=ScheduledSplit.ParentTransactionScheduleID\n" +
//                    "WHERE ScheduledTransaction.ScheduleID IS NULL)"
//        )
        foreignKeyMigration(
            connection,
            true,
            "ScheduledSplit",
            ForeignKeyData(
                "ParentTransactionScheduleID",
                "ScheduledTransaction",
                "ScheduleID"
            ),
            ForeignKeyData(
                "CategoryCategoryID",
                "Category",
                "CategoryID"
            ),
            ForeignKeyData(
                "ProjectProjectID",
                "Project",
                "ProjectID"
            )
        )
        foreignKeyMigration(
            connection,
            false,
            "ScheduledTransaction",
            ForeignKeyData(
                "ReceiverReceiverID",
                "Receiver",
                "ReceiverID"
            ),
            ForeignKeyData(
                "AccountAccountID",
                "Account",
                "AccountID"
            ),
            ForeignKeyData(
                "CategoryCategoryID",
                "Category",
                "CategoryID"
            ),
            ForeignKeyData(
                "ProjectProjectID",
                "Project",
                "ProjectID"
            ),
            ForeignKeyData(
                "OtherTransactionScheduleID",
                "ScheduledTransaction",
                "ScheduleID"
            )
        )
        // removing splits without transaction
//        connection.execSQL(
//            "DELETE FROM Split WHERE SplitID IN (\n" +
//                    "SELECT SplitID FROM Split \n" +
//                    "LEFT JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID\n" +
//                    "WHERE `Transaction`.TransactionID IS NULL)"
//        )
        foreignKeyMigration(
            connection,
            true,
            "Split",
            ForeignKeyData(
                "ParentTransactionTransactionID",
                "Transaction",
                "TransactionID"
            ),
            ForeignKeyData(
                "CategoryCategoryID",
                "Category",
                "CategoryID"
            ),
            ForeignKeyData(
                "ProjectProjectID",
                "Project",
                "ProjectID"
            )
        )
        foreignKeyMigration(
            connection,
            false,
            "TagTransaction",
            ForeignKeyData(
                "TagId",
                "Tags",
                "Id"
            ),
            ForeignKeyData(
                "TransactionId",
                "Transaction",
                "TransactionID"
            )
        )
        foreignKeyMigration(
            connection,
            false,
            "Transaction",
            ForeignKeyData(
                "ReceiverReceiverID",
                "Receiver",
                "ReceiverID"
            ),
            ForeignKeyData(
                "AccountAccountID",
                "Account",
                "AccountID"
            ),
            ForeignKeyData(
                "CategoryCategoryID",
                "Category",
                "CategoryID"
            ),
            ForeignKeyData(
                "ProjectProjectID",
                "Project",
                "ProjectID"
            ),
            ForeignKeyData(
                "OtherTransactionTransactionID",
                "Transaction",
                "TransactionID"
            )
        )
        foreignKeyMigration(
            connection,
            false,
            "TransactionImage",
            ForeignKeyData(
                "ParentTransactionTransactionID",
                "Transaction",
                "TransactionID"
            )
        )
        foreignKeyMigration(
            connection,
            false,
            "TransactionLocation",
            ForeignKeyData(
                "ParentTransactionTransactionID",
                "Transaction",
                "TransactionID"
            )
        )

        //Removing temporary indices
        connection.getSqlInfo()
            .forEach { info -> connection.execSQL("DROP ${info.type} IF EXISTS `${info.name}`") }
    }

    private fun updatePrimaryKeys(connection: SQLiteConnection) {
        primaryKeyMigration(connection, "Account", "AccountID")
        primaryKeyMigration(connection, "AccountGroupPair", "AccountGroupPairID")
        primaryKeyMigration(connection, "AccountsGroup", "AccountsGroupID")
        primaryKeyMigration(connection, "Budget", "BudgetID")
        primaryKeyMigration(connection, "BudgetAccount", "BudgetAccountID")
        primaryKeyMigration(connection, "BudgetCategory", "BudgetCategoryID")
        primaryKeyMigration(connection, "BudgetProject", "BudgetProjectID")
        primaryKeyMigration(connection, "BudgetReceiver", "BudgetReceiverID")
        primaryKeyMigration(connection, "Category", "CategoryID")
        primaryKeyMigration(connection, "Currency", "CurrencyID")
        primaryKeyMigration(connection, "CurrencyRate", "RateID")
        primaryKeyMigration(connection, "HistoryScheduledSplit", "HistorySplitID")
        primaryKeyMigration(connection, "HistoryScheduledTransaction", "HistoryScheduleID")
        primaryKeyMigration(connection, "Option", "OptionID")
        primaryKeyMigration(connection, "Project", "ProjectID")
        primaryKeyMigration(connection, "Receiver", "ReceiverID")
        primaryKeyMigration(connection, "ScheduledSplit", "SplitID")
        primaryKeyMigration(connection, "ScheduledTransaction", "ScheduleID")
        primaryKeyMigration(connection, "Split", "SplitID")
        primaryKeyMigration(connection, "Tags", "Id")
        primaryKeyMigration(connection, "TagTransaction", "Id")
        primaryKeyMigration(connection, "Transaction", "TransactionID")
        primaryKeyMigration(connection, "TransactionImage", "TransactionImageID")
        primaryKeyMigration(connection, "TransactionLocation", "TransactionLocationID")
    }

    private suspend fun updateOptions(connection: SQLiteConnection) {
        mapId(connection, "lastusedaccountid", "Account")
        mapId(connection, "lastusedcategoryid", "Category")
        mapId(connection, "lastusedtransferaccountid", "Account")
        mapId(connection, "lastusedprojectid", "Project")
        mapId(connection, "quickinputaccountid", "Account")

        getOption(connection, "accountsorder")?.let { value ->
//            val time = Date().time
            val items = value.split("&".toRegex())
                .mapNotNull { it.split("=".toRegex()).lastOrNull() }
            val with = items.joinToString(", ")
            val sql =
                "SELECT SyncId, Id FROM IdReference WHERE TableName='Account' AND Id IN ($with)"
            val uuids = connection.prepare(sql).use { cursor ->
                val table = hashMapOf<Int, String>()
                while (cursor.step())
                    table[cursor.getInt(1)] = cursor.getText(0)
                items
                    .mapNotNull { it.toIntOrNull() }
                    .mapNotNull { table[it] }
            }
            setOption(connection, "accountsorder", uuids.joinToString(","))
//            Log.d("Migration12", "setOption accountsorder in ${Date().time - time}ms")
        }

        getOption(connection, "accountsontile")?.let { value ->
//            val time = Date().time
            val items = value.split("&".toRegex())
                .mapNotNull { it.split("=".toRegex()).lastOrNull() }
            val with = items.joinToString(", ")
            val sql =
                "SELECT SyncId, Id FROM IdReference WHERE TableName='Account' AND Id IN ($with)"
            val uuids = connection.prepare(sql).use { cursor ->
                val table = hashMapOf<Int, String>()
                while (cursor.step())
                    table[cursor.getInt(1)] = cursor.getText(0)
                items
                    .mapNotNull { it.toIntOrNull() }
                    .mapNotNull { table[it] }
            }
            setOption(connection, "accountsontile", uuids.joinToString(","))
//            Log.d("Migration12", "setOption accountsontile in ${Date().time - time}ms")
        }

        getOption(connection, "groupsviewastiles")?.let { value ->
//            val time = Date().time
            val ids = value.split("&".toRegex()).map { it.split("=".toRegex()).toTypedArray() }
            ids.forEach { pair ->
                pair[0] = getSyncId(connection, "AccountsGroup", pair[0]) ?: ""
            }
            setOption(
                connection, "groupsviewastiles",
                ids.filter { it[0].isNotBlank() }.joinToString("&") { "${it[0]}=${it[1]}" })
//            Log.d("Migration12", "setOption groupsviewastiles in ${Date().time - time}ms")
        }

        getOption(connection, "backupcloudservices")?.let { value ->
//            val time = Date().time
            val ids = value.split("&".toRegex()).map { it.split("=".toRegex()).last() }
            setOption(
                connection, "backupcloudservices",
                ids.joinToString(",")
            )
//            Log.d("Migration12", "setOption backupcloudservices in ${Date().time - time}ms")
        }

        connection.prepare("SELECT OptionID, Name, Value FROM Option WHERE Name LIKE 'container_report_moneywallet.reports%'")
            .use {
                val items = ArrayList<Option>()
                while (it.step())
                    items.add(
                        Option(
                            Uuid.parse(it.getText(0)),
                            it.getText(1),
                            it.getText(2)
                        )
                    )
                items
            }
            .forEach { option ->
//                val time = Date().time
                patchXmlList(connection, option, "Accounts", "Account")
                patchXmlList(connection, option, "Categories", "Category")
                patchXmlList(connection, option, "Projects", "Project")
                patchXmlList(connection, option, "Receivers", "Receiver")
                patchXmlId(connection, option, "CurrencyID", "Currency")
                patchXmlId(connection, option, "AccountID", "Account")

                connection.prepare("UPDATE Option SET Value=? WHERE OptionID=?").use {
                    if (option.value == null)
                        it.bindNull(1)
                    else
                        it.bindText(1, option.value!!)
                    it.bindText(2, option.id.asString())
                    it.step()
                }
//                Log.d("Migration12", "container ${option.name} in ${Date().time - time}ms")
            }
    }

    private suspend fun patchXmlId(
        connection: SQLiteConnection,
        option: Option,
        keyName: String,
        tableName: String
    ) {
//        val time = Date().time
        option.value = PreferenceMigration9.patchReportXmlId(
            getId = { tableName, id ->
                connection.prepare("SELECT SyncId FROM IdReference WHERE TableName=:tableName AND Id=:id")
                    .use {
                        it.bindText(1, tableName)
                        it.bindInt(2, id)
                        if (it.step())
                            if (it.isNull(0))
                                null
                            else
                                it.getText(0)
                        else
                            null
                    }
            },
            option.value!!,
            keyName,
            tableName
        )
//        Log.d("Migration12", "patchXmlId ${option.name} $keyName in ${Date().time - time}ms")
    }

    private suspend fun patchXmlList(
        connection: SQLiteConnection,
        option: Option,
        keyName: String,
        tableName: String
    ) {
//        val time = currentLocalDateTime().toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
        option.value = PreferenceMigration9.patchReportXmlList(
            getReferences = { tn, ids ->
                val list = ids.joinToString(",")
                connection.prepare("SELECT * FROM IdReference WHERE TableName=? AND Id IN ($list)")
                    .use {
                        it.bindText(1, tn)
                        val result = mutableListOf<String>()
                        while (it.step()) {
                            result.add(it.getText(0))
                        }
                        return@use result
                    }
            },
            option.value!!,
            keyName,
            tableName
        )
//        Log.d("Migration12", "patchXmlList ${option.name} $keyName in ${Date().time - time}ms")
    }

    private fun mapId(connection: SQLiteConnection, option: String, table: String) {
        val id = getOption(connection, option) ?: return
        val uuid = getSyncId(connection, table, id)
        setOption(connection, option, uuid)
    }

    private fun getOption(connection: SQLiteConnection, option: String): String? =
        connection.prepare("SELECT Value FROM Option WHERE Name LIKE '%' || ?").use {
            it.bindText(1, option)
            if (it.step())
                if (it.isNull(0))
                    null
                else
                    it.getText(0).let { value ->
                        value.ifBlank { null }
                    }
            else
                null
        }

    private fun getSyncId(connection: SQLiteConnection, table: String, id: String): String? =
        connection.prepare("SELECT SyncId FROM IdReference WHERE TableName=? AND Id=?")
            .use {
                it.bindText(1, table)
                it.bindText(2, id)
                if (it.step())
                    it.getText(0)
                else
                    null
            }

    private fun setOption(connection: SQLiteConnection, option: String, value: String?) =
        if (value.isNullOrBlank()) {
            connection.prepare("DELETE FROM Option WHERE Name LIKE '%' || ?").use {
                it.bindText(1, option)
                it.step()
            }
        } else {
            connection.prepare("UPDATE Option SET Value=? WHERE Name LIKE '%'|| ?").use {
                it.bindText(1, value)
                it.bindText(2, option)
                it.step()
            }
        }

    data class ForeignKeyData(
        val secondaryColumn: String,
        val primaryTableName: String,
        val primaryColumn: String,
        val setNullValues: Boolean = false
    )

    private fun foreignKeyMigration(
        connection: SQLiteConnection,
        fillNulls: Boolean,
        secondaryTableName: String,
        vararg keys: ForeignKeyData
    ) {
//        val time = Date().time
        connection.execSQL("UPDATE `$secondaryTableName` SET SyncId=UPPER(SyncId) WHERE SyncId!=UPPER(SyncId)")
        connection.execSQL("UPDATE `$secondaryTableName` SET SyncId=(select substr(u,1,8)||'-'||substr(u,9,4)||'-4'||substr(u,13,3)|| '-'||v||substr(u,17,3)||'-'||substr(u,21,12) from (select upper(hex(randomblob(16))) as u, substr('89ab',abs(random()) % 4 + 1, 1) as v, ROWID)) WHERE SyncId IN (SELECT SyncId FROM `$secondaryTableName` GROUP BY SyncId HAVING COUNT(*)>1)")
        connection.execSQL("UPDATE `$secondaryTableName` SET SyncId=(select substr(u,1,8)||'-'||substr(u,9,4)||'-4'||substr(u,13,3)|| '-'||v||substr(u,17,3)||'-'||substr(u,21,12) from (select upper(hex(randomblob(16))) as u, substr('89ab',abs(random()) % 4 + 1, 1) as v, ROWID)) WHERE SyncId='${emptyGuid().asString()}'")
//        Log.d(
//            "Migration12",
//            "foreignKeyMigration $secondaryTableName SYNCID in ${Date().time - time}ms"
//        )

        val indices = connection.getSqlInfo().filter { it.type == "index" }
        keys.forEach {
            val hasIndex =
                indices.any { o -> o.name == "${it.primaryTableName}_${it.primaryColumn}" && o.tableName == it.primaryTableName }
            if (!hasIndex)
                connection.execSQL("DROP INDEX IF EXISTS `${it.primaryTableName}_${it.primaryColumn}`")
            connection.execSQL("CREATE INDEX IF NOT EXISTS `${it.primaryTableName}_${it.primaryColumn}` ON `${it.primaryTableName}` (${it.primaryColumn})")
        }
//        Log.d(
//            "Migration12",
//            "foreignKeyMigration $secondaryTableName BEFORE UPDATE in ${Date().time - time}ms"
//        )
        keys.forEach { connection.execSQL("ALTER TABLE `$secondaryTableName` ADD COLUMN `${it.secondaryColumn}_ForeignId` TEXT") }
        val setClause =
            keys.joinToString(", ") { "${it.secondaryColumn}_ForeignId=(SELECT SyncID FROM `${it.primaryTableName}` AS SOURCE WHERE SOURCE.${it.primaryColumn}=`${secondaryTableName}`.${it.secondaryColumn})" }
        connection.execSQL("UPDATE `$secondaryTableName` SET $setClause")
//        Log.d(
//            "Migration12",
//            "foreignKeyMigration $secondaryTableName UPDATE in ${Date().time - time}ms"
//        )
//        database.query("explain query plan UPDATE `$secondaryTableName` SET $q").use {
//            while (it.moveToNext())
//                Log.d("Migration12", "foreignKeyMigration $secondaryTableName: ${it.getString(3)}")
//        }
        keys.filter { it.setNullValues }
            .forEach {
//                database.query("SELECT `${it.secondaryColumn}` FROM `$secondaryTableName` WHERE ${it.secondaryColumn}_ForeignId IS NULL GROUP BY `${it.secondaryColumn}`").use { cursor ->
//                    while (cursor.moveToNext()) {
//                        val id = cursor.getInt(0)
//                        database.execSQL("UPDATE `$secondaryTableName` SET ${it.secondaryColumn}_ForeignId='${Uuid.new().asString()}' WHERE `${it.secondaryColumn}`=$id")
//                    }
//                }
//                database.execSQL("UPDATE `$secondaryTableName` SET ${it.secondaryColumn}_ForeignId=(select substr(u,1,8)||'-'||substr(u,9,4)||'-4'||substr(u,13,3)|| '-'||v||substr(u,17,3)||'-'||substr(u,21,12) from (select upper(hex(randomblob(16))) as u, substr('89ab',abs(random()) % 4 + 1, 1) as v, ROWID)) WHERE `${it.secondaryColumn}` IN (SELECT `${it.secondaryColumn}` FROM `$secondaryTableName` WHERE ${it.secondaryColumn}_ForeignId IS NULL GROUP BY `${it.secondaryColumn}`)")
                connection.execSQL(
                    """
                    WITH ITEMS(id, uuid) AS (SELECT `${it.secondaryColumn}` as id, (select substr(u,1,8)||'-'||substr(u,9,4)||'-4'||substr(u,13,3)|| '-'||v||substr(u,17,3)||'-'||substr(u,21,12) from (select upper(hex(randomblob(16))) as u, substr('89ab',abs(random()) % 4 + 1, 1) as v, ROWID)) as uuid FROM `$secondaryTableName` WHERE ${it.secondaryColumn}_ForeignId IS NULL GROUP BY id)
                    UPDATE `$secondaryTableName` SET ${it.secondaryColumn}_ForeignId=(SELECT uuid FROM ITEMS WHERE ITEMS.id=`${it.secondaryColumn}` LIMIT 1)
                    WHERE `${it.secondaryColumn}` IN (SELECT id FROM ITEMS)"""
                )
                connection.execSQL("UPDATE `$secondaryTableName` SET ${it.secondaryColumn}_ForeignId='00000000-0000-0000-0000-000000000000' WHERE ${it.secondaryColumn}_ForeignId IS NULL")
            }

        var createSQLQuery = connection.getCreateSql(secondaryTableName)
        // updated type with string uuid
        keys.forEach {
            createSQLQuery = createSQLQuery
                .replace("\t", " ")
                .replace("`${it.secondaryColumn}` INTEGER", "`${it.secondaryColumn}` TEXT")
                .replace("\"${it.secondaryColumn}\" INTEGER", "`${it.secondaryColumn}` TEXT")
                .replace("`${it.secondaryColumn}_ForeignId` TEXT,", "")
        }
        while (createSQLQuery.contains("  "))
            createSQLQuery = createSQLQuery.replace("  ", " ")

        val secondaryColumns = keys.map { it.secondaryColumn }
        val columnsInfo = connection.tableColumns(secondaryTableName)
        val tableColumns = columnsInfo
            .filter { !secondaryColumns.contains(it.name) }
            .map { it.name }
        val insertColumns = tableColumns
            .map { it.replace("_ForeignId", "") }
            .joinToString(",") { "`${it}`" }
        val selectColumns = tableColumns.joinToString(",") { "`${it}`" }
        connection.execSQL("DROP TABLE IF EXISTS `${secondaryTableName}_tmp`")
        connection.execSQL("ALTER TABLE `$secondaryTableName` RENAME TO `${secondaryTableName}_tmp`")
        connection.execSQL(createSQLQuery)
        val notNullColumns = keys
            .filter { columnsInfo.any { col -> col.name == it.secondaryColumn && col.notNull } }
            .map { "${it.secondaryColumn}_ForeignId" }
        val condition = if (notNullColumns.isNotEmpty())
            "WHERE " + notNullColumns.joinToString(" AND ") { "($it IS NOT NULL)" }
        else
            ""
        // Filling with new uuid values "unknown" keys
        if (fillNulls) {
            notNullColumns.forEach { column ->
                connection.prepare("SELECT ROWID FROM `${secondaryTableName}_tmp` WHERE $column IS NULL")
                    .use { stmt ->
                        while (stmt.step()) {
                            connection.execSQL(
                                "UPDATE `${secondaryTableName}_tmp` SET $column='${
                                    Uuid.new().toString().uppercase()
                                }' WHERE ROWID = ${stmt.getInt(0)}"
                            )
                        }
                    }
            }
        }
        // Copy data from temporary table to the result
        connection.execSQL("INSERT INTO `$secondaryTableName` ($insertColumns) SELECT $selectColumns FROM `${secondaryTableName}_tmp` $condition")
        connection.execSQL("DROP TABLE IF EXISTS `${secondaryTableName}_tmp`")
//        Log.d("Migration12", "foreignKeyMigration $secondaryTableName in ${Date().time - time}ms")
    }

    private fun primaryKeyMigration(
        connection: SQLiteConnection,
        tableName: String,
        idColumn: String
    ) {
//        val time = Date().time
        connection.execSQL("INSERT INTO `IdReference` (TableName, Id, SyncId) SELECT '$tableName', `$idColumn`, SyncId FROM `$tableName`")

        var createSQLQuery = connection.getCreateSql(tableName)
        createSQLQuery = createSQLQuery
            .replace("\t", " ")
            .replace("`$idColumn` INTEGER NOT NULL", "`$idColumn` TEXT NOT NULL")
            .replace("\"$idColumn\" INTEGER NOT NULL", "`$idColumn` TEXT NOT NULL")
            .replace("PRIMARY KEY(\"SyncId\")", "PRIMARY KEY(`$idColumn`)")
            .replace("PRIMARY KEY(`SyncId`)", "PRIMARY KEY(`$idColumn`)")
            .replace(", `SyncId` TEXT NOT NULL DEFAULT '00000000-0000-0000-0000-000000000000'", "")
            .replace(",`SyncId` TEXT NOT NULL DEFAULT '00000000-0000-0000-0000-000000000000'", "")

        val tableColumns =
            connection.tableColumns(tableName).filter { it.name != idColumn }.map { it.name }
        val insertColumns = tableColumns
            .map { if (it == "SyncId") idColumn else it }
            .joinToString(",") { "`${it}`" }
        val selectColumns = tableColumns.joinToString(",") { "`${it}`" }
        connection.execSQL("DROP TABLE IF EXISTS `${tableName}_tmp`")
        connection.execSQL("ALTER TABLE `$tableName` RENAME TO `${tableName}_tmp`")
        connection.execSQL(createSQLQuery)
        connection.execSQL("INSERT INTO `$tableName` ($insertColumns) SELECT $selectColumns FROM `${tableName}_tmp`")
        connection.execSQL("DROP TABLE IF EXISTS `${tableName}_tmp`")
//        Log.d("Migration12", "primaryKeyMigration $tableName in ${Date().time - time}ms")
    }
}
