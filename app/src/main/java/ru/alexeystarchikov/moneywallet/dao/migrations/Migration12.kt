package ru.alexeystarchikov.moneywallet.dao.migrations

import android.util.Log
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.models.Option
import java.util.*
import kotlin.collections.ArrayList

/**
 * Change integer ids to uuid
 * Need to remove "primary id" column and replace it with "SyncId"
 */
object Migration12 {
    @JvmStatic
    val MIGRATION: AppMigrationBase = object : AppMigrationBase(11, 12) {
        override fun doMigrate(database: SupportSQLiteDatabase) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `IdReference` (`pk` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `TableName` TEXT NOT NULL, `Id` INTEGER NOT NULL, `SyncId` TEXT NOT NULL)")
            database.execSQL("CREATE INDEX IF NOT EXISTS `IdReference_TableNameAndIdIndex` ON `IdReference` (TableName, Id)")

            val masterInfo = database.getSqlInfo()
            //Removing triggers and indexes
            for (info in masterInfo) {
                database.execSQL("DROP ${info.type} IF EXISTS `${info.name}`")
            }

            //Step 1. Updating foreign keys
            updateForeignKeys(database)

            //Step 2. Updating primary keys
            updatePrimaryKeys(database)

            //Step 3. Update Options table
            updateOptions(database)

            //Restoring indices and triggers
            for (info in masterInfo) {
                database.execSQL(info.sql)
            }
            Indices.createIndices(database)
            Triggers.createTriggers(database)
        }

        override fun doUpdateVersion(database: SupportSQLiteDatabase) {
            database.updateDb(3, 0, 12)
        }
    }

    private fun updateForeignKeys(database: SupportSQLiteDatabase) {
        foreignKeyMigration(
            database,
            "Account",
            ForeignKeyData("CurrencyCurrencyID", "Currency", "CurrencyID")
        )
        foreignKeyMigration(
            database,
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
            database,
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
            database,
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
            database,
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
            database,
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
            database,
            "Category",
            ForeignKeyData(
                "ParentCategoryCategoryID",
                "Category",
                "CategoryID"
            )
        )
        foreignKeyMigration(
            database,
            "CurrencyRate",
            ForeignKeyData(
                "ParentCurrencyCurrencyID",
                "Currency",
                "CurrencyID"
            )
        )
        // removing splits without transaction
        database.execSQL(
            "DELETE FROM HistoryScheduledSplit WHERE HistorySplitID IN (\n" +
                    "SELECT HistorySplitID FROM HistoryScheduledSplit \n" +
                    "LEFT JOIN `HistoryScheduledTransaction` ON `HistoryScheduledTransaction`.HistoryScheduleID=HistoryScheduledSplit.ParentTransactionHistoryScheduleID\n" +
                    "WHERE HistoryScheduledTransaction.HistoryScheduleID IS NULL)"
        )
        foreignKeyMigration(
            database,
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
            database,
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
            database,
            "Project",
            ForeignKeyData(
                "ParentProjectProjectID",
                "Project",
                "ProjectID"
            )
        )
        // removing splits without transaction
        database.execSQL(
            "DELETE FROM ScheduledSplit WHERE SplitID IN (\n" +
                    "SELECT SplitID FROM ScheduledSplit \n" +
                    "LEFT JOIN ScheduledTransaction ON ScheduledTransaction.ScheduleID=ScheduledSplit.ParentTransactionScheduleID\n" +
                    "WHERE ScheduledTransaction.ScheduleID IS NULL)"
        )
        foreignKeyMigration(
            database,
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
            database,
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
        database.execSQL(
            "DELETE FROM Split WHERE SplitID IN (\n" +
                    "SELECT SplitID FROM Split \n" +
                    "LEFT JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID\n" +
                    "WHERE `Transaction`.TransactionID IS NULL)"
        )
        foreignKeyMigration(
            database,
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
            database,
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
            database,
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
            database,
            "TransactionImage",
            ForeignKeyData(
                "ParentTransactionTransactionID",
                "Transaction",
                "TransactionID"
            )
        )
        foreignKeyMigration(
            database,
            "TransactionLocation",
            ForeignKeyData(
                "ParentTransactionTransactionID",
                "Transaction",
                "TransactionID"
            )
        )

        //Removing temporary indices
        database.getSqlInfo()
            .forEach { info -> database.execSQL("DROP ${info.type} IF EXISTS `${info.name}`") }
    }

    private fun updatePrimaryKeys(database: SupportSQLiteDatabase) {
        primaryKeyMigration(database, "Account", "AccountID")
        primaryKeyMigration(database, "AccountGroupPair", "AccountGroupPairID")
        primaryKeyMigration(database, "AccountsGroup", "AccountsGroupID")
        primaryKeyMigration(database, "Budget", "BudgetID")
        primaryKeyMigration(database, "BudgetAccount", "BudgetAccountID")
        primaryKeyMigration(database, "BudgetCategory", "BudgetCategoryID")
        primaryKeyMigration(database, "BudgetProject", "BudgetProjectID")
        primaryKeyMigration(database, "BudgetReceiver", "BudgetReceiverID")
        primaryKeyMigration(database, "Category", "CategoryID")
        primaryKeyMigration(database, "Currency", "CurrencyID")
        primaryKeyMigration(database, "CurrencyRate", "RateID")
        primaryKeyMigration(database, "HistoryScheduledSplit", "HistorySplitID")
        primaryKeyMigration(database, "HistoryScheduledTransaction", "HistoryScheduleID")
        primaryKeyMigration(database, "Option", "OptionID")
        primaryKeyMigration(database, "Project", "ProjectID")
        primaryKeyMigration(database, "Receiver", "ReceiverID")
        primaryKeyMigration(database, "ScheduledSplit", "SplitID")
        primaryKeyMigration(database, "ScheduledTransaction", "ScheduleID")
        primaryKeyMigration(database, "Split", "SplitID")
        primaryKeyMigration(database, "Tags", "Id")
        primaryKeyMigration(database, "TagTransaction", "Id")
        primaryKeyMigration(database, "Transaction", "TransactionID")
        primaryKeyMigration(database, "TransactionImage", "TransactionImageID")
        primaryKeyMigration(database, "TransactionLocation", "TransactionLocationID")
    }

    private fun updateOptions(database: SupportSQLiteDatabase) {
        mapId(database, "lastusedaccountid", "Account")
        mapId(database, "lastusedcategoryid", "Category")
        mapId(database, "lastusedtransferaccountid", "Account")
        mapId(database, "lastusedprojectid", "Project")
        mapId(database, "quickinputaccountid", "Account")

        getOption(database, "accountsorder")?.let { value ->
            val time = Date().time
            val items = value.split("&".toRegex())
                .mapNotNull { it.split("=".toRegex()).lastOrNull() }
            val with = items.joinToString(", ")
            val sql =
                "SELECT SyncId, Id FROM IdReference WHERE TableName='Account' AND Id IN ($with)"
            val uuids = database.query(sql).use { cursor ->
                val table = hashMapOf<Int, String>()
                while (cursor.moveToNext())
                    table[cursor.getInt(1)] = cursor.getString(0)
                items
                    .mapNotNull { it.toIntOrNull() }
                    .mapNotNull { table[it] }
            }
            setOption(database, "accountsorder", uuids.joinToString(","))
            Log.d("Migration12", "setOption accountsorder in ${Date().time - time}ms")
        }

        getOption(database, "accountsontile")?.let { value ->
            val time = Date().time
            val items = value.split("&".toRegex())
                .mapNotNull { it.split("=".toRegex()).lastOrNull() }
            val with = items.joinToString(", ")
            val sql =
                "SELECT SyncId, Id FROM IdReference WHERE TableName='Account' AND Id IN ($with)"
            val uuids = database.query(sql).use { cursor ->
                val table = hashMapOf<Int, String>()
                while (cursor.moveToNext())
                    table[cursor.getInt(1)] = cursor.getString(0)
                items
                    .mapNotNull { it.toIntOrNull() }
                    .mapNotNull { table[it] }
            }
            setOption(database, "accountsontile", uuids.joinToString(","))
            Log.d("Migration12", "setOption accountsontile in ${Date().time - time}ms")
        }

        getOption(database, "groupsviewastiles")?.let { value ->
            val time = Date().time
            val ids = value.split("&".toRegex()).map { it.split("=".toRegex()).toTypedArray() }
            ids.forEach { pair ->
                pair[0] = getSyncId(database, "AccountsGroup", pair[0]) ?: ""
            }
            setOption(database, "groupsviewastiles",
                ids.filter { it[0].isNotBlank() }.joinToString("&") { "${it[0]}=${it[1]}" })
            Log.d("Migration12", "setOption groupsviewastiles in ${Date().time - time}ms")
        }

        getOption(database, "backupcloudservices")?.let { value ->
            val time = Date().time
            val ids = value.split("&".toRegex()).map { it.split("=".toRegex()).last() }
            setOption(
                database, "backupcloudservices",
                ids.joinToString(",")
            )
            Log.d("Migration12", "setOption backupcloudservices in ${Date().time - time}ms")
        }

        database.query("SELECT OptionID, Name, Value FROM Option WHERE Name LIKE 'container_report_moneywallet.reports%'")
            .use {
                val items = ArrayList<Option>()
                while (it.moveToNext())
                    items.add(
                        Option(
                            it.getUUID(0)!!,
                            it.getString(1),
                            it.getString(2)
                        )
                    )
                items
            }
            .forEach { option ->
                val time = Date().time
                patchXmlList(database, option, "Accounts", "Account")
                patchXmlList(database, option, "Categories", "Category")
                patchXmlList(database, option, "Projects", "Project")
                patchXmlList(database, option, "Receivers", "Receiver")
                patchXmlId(database, option, "CurrencyID", "Currency")
                patchXmlId(database, option, "AccountID", "Account")

                database.execSQL(
                    "UPDATE Option SET Value=? WHERE OptionID=?",
                    arrayOf(option.value, option.id.asString())
                )
                Log.d("Migration12", "container ${option.name} in ${Date().time - time}ms")
            }
    }

    private fun patchXmlId(
        database: SupportSQLiteDatabase,
        option: Option,
        keyName: String,
        tableName: String
    ) {
        val time = Date().time
        val nameIndex = option.value!!.indexOf("<Name>$keyName</Name>")
        if (nameIndex >= 0) {
            var endIndex = option.value!!.indexOf("</ContainerValue>", nameIndex)
            var t1 = option.value!!.indexOf("&lt;int&gt;", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return
            var t2 = option.value!!.indexOf("</Value>", nameIndex)
            if (t1 < 0 || t2 >= endIndex)
                return
            val id = option.value!!.substring(t1 + 11, t2 - 12)
            val uuid = getSyncId(database, tableName, id)
            option.value = option.value!!.substring(0, t1) +
                    "&lt;guid&gt;$uuid&lt;/guid&gt;" +
                    option.value!!.substring(t2)
            endIndex = option.value!!.indexOf("</ContainerValue>", nameIndex)
            t1 = option.value!!.indexOf("<ValueType>", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return
            t2 = option.value!!.indexOf("</ValueType>", t1 + 1)
            if (t1 < 0 || t2 >= endIndex)
                return
            option.value = option.value!!.substring(0, t1) +
                    "<ValueType>System.Guid" +
                    option.value!!.substring(t2)
        }
        Log.d("Migration12", "patchXmlId ${option.name} $keyName in ${Date().time - time}ms")
    }

    private fun patchXmlList(
        database: SupportSQLiteDatabase,
        option: Option,
        keyName: String,
        tableName: String
    ) {
        val time = Date().time
        val nameIndex = option.value!!.indexOf("<Name>$keyName</Name>")
        if (nameIndex >= 0) {
            var endIndex = option.value!!.indexOf("</ContainerValue>", nameIndex)
            var t1 = option.value!!.indexOf("ArrayOfInt", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return
            option.value = option.value!!.substring(0, t1) +
                    "ArrayOfGuid" +
                    option.value!!.substring(t1 + 10)
            endIndex = option.value!!.indexOf("</ContainerValue>", nameIndex)
            t1 = option.value!!.indexOf("ArrayOfInt", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return
            option.value = option.value!!.substring(0, t1) +
                    "ArrayOfGuid" +
                    option.value!!.substring(t1 + 10)

            t1 = option.value!!.indexOf("&lt;int&gt;", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return
            var t2 = option.value!!.indexOf("&lt;/ArrayOfGuid&gt;", t1 + 1)
            if (t2 < 0 || t2 >= endIndex)
                return
            val itemsString = option.value!!.substring(t1, t2)
                .replace("&lt;int&gt;", "")
            val items = itemsString.split("&lt;/int&gt;")
                .map { it.trim() }
                .filter { it.isNotBlank() }
            val with = items.joinToString(", ")
            val sql =
                "SELECT SyncId, Id FROM IdReference WHERE TableName='$tableName' AND Id IN ($with)"
            val uuids = database.query(sql).use { cursor ->
                val table = hashMapOf<Int, String>()
                while (cursor.moveToNext())
                    table[cursor.getInt(1)] = cursor.getString(0)
                items
                    .mapNotNull { it.toIntOrNull() }
                    .mapNotNull { table[it] }
            }
            val newValue = uuids.joinToString("\n") { "  &lt;guid&gt;$it&lt;/guid&gt;" } + "\n"
            option.value = option.value!!.substring(0, t1) +
                    newValue +
                    option.value!!.substring(t2)

            endIndex = option.value!!.indexOf("</ContainerValue>", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return
            t1 = option.value!!.indexOf("<ValueType>", nameIndex)
            if (t2 < 0 || t2 >= endIndex)
                return
            t2 = option.value!!.indexOf("</ValueType>", nameIndex)
            option.value = option.value!!.substring(0, t1) +
                    "<ValueType>System.Guid[]" +
                    option.value!!.substring(t2)
        }
        Log.d("Migration12", "patchXmlList ${option.name} $keyName in ${Date().time - time}ms")
    }

    private fun mapId(database: SupportSQLiteDatabase, option: String, table: String) {
        val id = getOption(database, option) ?: return
        val uuid = getSyncId(database, table, id)
        setOption(database, option, uuid)
    }

    private fun getOption(database: SupportSQLiteDatabase, option: String): String? =
        database.query("SELECT Value FROM Option WHERE Name LIKE '%' || ?", arrayOf(option)).use {
            if (it.moveToNext())
                it.getString(0).let { value ->
                    if (value.isNullOrBlank())
                        null
                    else
                        value
                }
            else
                null
        }

    private fun getSyncId(database: SupportSQLiteDatabase, table: String, id: String): String? =
        database.query(
            "SELECT SyncId FROM IdReference WHERE TableName=? AND Id=?",
            arrayOf(table, id)
        )
            .use {
                if (it.moveToNext())
                    it.getUUID(0)?.asString()
                else
                    null
            }

    private fun setOption(database: SupportSQLiteDatabase, option: String, value: String?) =
        if (value.isNullOrBlank())
            database.execSQL("DELETE FROM Option WHERE Name LIKE '%' || ?", arrayOf(option))
        else
            database.execSQL(
                "UPDATE Option SET Value=? WHERE Name LIKE '%'|| ?",
                arrayOf(value, option)
            )

    data class ForeignKeyData(
        val secondaryColumn: String,
        val primaryTableName: String,
        val primaryColumn: String,
        val setNullValues: Boolean = false
    )

    private fun foreignKeyMigration(
        database: SupportSQLiteDatabase,
        secondaryTableName: String,
        vararg keys: ForeignKeyData
    ) {
        val time = Date().time
        database.execSQL("UPDATE `$secondaryTableName` SET SyncId=UPPER(SyncId) WHERE SyncId!=UPPER(SyncId)")
        database.execSQL("UPDATE `$secondaryTableName` SET SyncId=(select substr(u,1,8)||'-'||substr(u,9,4)||'-4'||substr(u,13,3)|| '-'||v||substr(u,17,3)||'-'||substr(u,21,12) from (select upper(hex(randomblob(16))) as u, substr('89ab',abs(random()) % 4 + 1, 1) as v, ROWID)) WHERE SyncId IN (SELECT SyncId FROM `$secondaryTableName` GROUP BY SyncId HAVING COUNT(*)>1)")
        database.execSQL("UPDATE `$secondaryTableName` SET SyncId=(select substr(u,1,8)||'-'||substr(u,9,4)||'-4'||substr(u,13,3)|| '-'||v||substr(u,17,3)||'-'||substr(u,21,12) from (select upper(hex(randomblob(16))) as u, substr('89ab',abs(random()) % 4 + 1, 1) as v, ROWID)) WHERE SyncId='${emptyGuid().asString()}'")
        Log.d(
            "Migration12",
            "foreignKeyMigration $secondaryTableName SYNCID in ${Date().time - time}ms"
        )

        val indices = database.getSqlInfo().filter { it.type == "index" }
        keys.forEach {
            val hasIndex =
                indices.any { o -> o.name == "${it.primaryTableName}_${it.primaryColumn}" && o.tableName == it.primaryTableName }
            if (!hasIndex)
                database.execSQL("DROP INDEX IF EXISTS `${it.primaryTableName}_${it.primaryColumn}`")
            database.execSQL("CREATE INDEX IF NOT EXISTS `${it.primaryTableName}_${it.primaryColumn}` ON `${it.primaryTableName}` (${it.primaryColumn})")
        }
        Log.d(
            "Migration12",
            "foreignKeyMigration $secondaryTableName BEFORE UPDATE in ${Date().time - time}ms"
        )
        keys.forEach { database.execSQL("ALTER TABLE `$secondaryTableName` ADD COLUMN `${it.secondaryColumn}_ForeignId` TEXT") }
        val setClause =
            keys.joinToString(", ") { "${it.secondaryColumn}_ForeignId=(SELECT SyncID FROM `${it.primaryTableName}` AS SOURCE WHERE SOURCE.${it.primaryColumn}=`${secondaryTableName}`.${it.secondaryColumn})" }
        database.execSQL("UPDATE `$secondaryTableName` SET $setClause")
        Log.d(
            "Migration12",
            "foreignKeyMigration $secondaryTableName UPDATE in ${Date().time - time}ms"
        )
//        database.query("explain query plan UPDATE `$secondaryTableName` SET $q").use {
//            while (it.moveToNext())
//                Log.d("Migration12", "foreignKeyMigration $secondaryTableName: ${it.getString(3)}")
//        }
        keys.filter { it.setNullValues }
            .forEach {
//                database.query("SELECT `${it.secondaryColumn}` FROM `$secondaryTableName` WHERE ${it.secondaryColumn}_ForeignId IS NULL GROUP BY `${it.secondaryColumn}`").use { cursor ->
//                    while (cursor.moveToNext()) {
//                        val id = cursor.getInt(0)
//                        database.execSQL("UPDATE `$secondaryTableName` SET ${it.secondaryColumn}_ForeignId='${UUID.randomUUID().asString()}' WHERE `${it.secondaryColumn}`=$id")
//                    }
//                }
//                database.execSQL("UPDATE `$secondaryTableName` SET ${it.secondaryColumn}_ForeignId=(select substr(u,1,8)||'-'||substr(u,9,4)||'-4'||substr(u,13,3)|| '-'||v||substr(u,17,3)||'-'||substr(u,21,12) from (select upper(hex(randomblob(16))) as u, substr('89ab',abs(random()) % 4 + 1, 1) as v, ROWID)) WHERE `${it.secondaryColumn}` IN (SELECT `${it.secondaryColumn}` FROM `$secondaryTableName` WHERE ${it.secondaryColumn}_ForeignId IS NULL GROUP BY `${it.secondaryColumn}`)")
                database.execSQL(
                    """
                    WITH ITEMS(id, uuid) AS (SELECT `${it.secondaryColumn}` as id, (select substr(u,1,8)||'-'||substr(u,9,4)||'-4'||substr(u,13,3)|| '-'||v||substr(u,17,3)||'-'||substr(u,21,12) from (select upper(hex(randomblob(16))) as u, substr('89ab',abs(random()) % 4 + 1, 1) as v, ROWID)) as uuid FROM `$secondaryTableName` WHERE ${it.secondaryColumn}_ForeignId IS NULL GROUP BY id)
                    UPDATE `$secondaryTableName` SET ${it.secondaryColumn}_ForeignId=(SELECT uuid FROM ITEMS WHERE ITEMS.id=`${it.secondaryColumn}` LIMIT 1)
                    WHERE `${it.secondaryColumn}` IN (SELECT id FROM ITEMS)"""
                )
                database.execSQL("UPDATE `$secondaryTableName` SET ${it.secondaryColumn}_ForeignId='00000000-0000-0000-0000-000000000000' WHERE ${it.secondaryColumn}_ForeignId IS NULL")
            }

        var createSQLQuery = database.getCreateSql(secondaryTableName)
        // updated type with string uuid
        keys.forEach {
            createSQLQuery = createSQLQuery
                .replace("`${it.secondaryColumn}` INTEGER", "`${it.secondaryColumn}` TEXT")
                .replace("\"${it.secondaryColumn}\" INTEGER", "`${it.secondaryColumn}` TEXT")
                .replace("`${it.secondaryColumn}_ForeignId` TEXT,", "")
        }
        while (createSQLQuery.contains("  "))
            createSQLQuery = createSQLQuery.replace("  ", " ")

        val secondaryColumns = keys.map { it.secondaryColumn }
        val columnsInfo = database.tableColumns(secondaryTableName)
        val tableColumns = columnsInfo
            .filter { !secondaryColumns.contains(it.name) }
            .map { it.name }
        val insertColumns = tableColumns
            .map { it.replace("_ForeignId", "") }
            .joinToString(",") { "`${it}`" }
        val selectColumns = tableColumns.joinToString(",") { "`${it}`" }
        database.execSQL("DROP TABLE IF EXISTS `${secondaryTableName}_tmp`")
        database.execSQL("ALTER TABLE `$secondaryTableName` RENAME TO `${secondaryTableName}_tmp`")
        database.execSQL(createSQLQuery)
        val notNullColumns = keys
            .filter { columnsInfo.any { col -> col.name == it.secondaryColumn && col.notNull } }
            .map { "${it.secondaryColumn}_ForeignId" }
        val condition = if (notNullColumns.isNotEmpty())
            "WHERE " + notNullColumns.joinToString(" AND ") { "($it IS NOT NULL)" }
        else
            ""
        database.execSQL("INSERT INTO `$secondaryTableName` ($insertColumns) SELECT $selectColumns FROM `${secondaryTableName}_tmp` $condition")
        database.execSQL("DROP TABLE IF EXISTS `${secondaryTableName}_tmp`")
        Log.d("Migration12", "foreignKeyMigration $secondaryTableName in ${Date().time - time}ms")
    }

    private fun primaryKeyMigration(
        database: SupportSQLiteDatabase,
        tableName: String,
        idColumn: String
    ) {
        val time = Date().time
        database.execSQL("INSERT INTO `IdReference` (TableName, Id, SyncId) SELECT '$tableName', `$idColumn`, SyncId FROM `$tableName`")

        var createSQLQuery = database.getCreateSql(tableName)
        createSQLQuery = createSQLQuery
            .replace("`$idColumn` INTEGER NOT NULL", "`$idColumn` TEXT NOT NULL")
            .replace("\"$idColumn\" INTEGER NOT NULL", "`$idColumn` TEXT NOT NULL")
            .replace("PRIMARY KEY(\"SyncId\")", "PRIMARY KEY(`$idColumn`)")
            .replace("PRIMARY KEY(`SyncId`)", "PRIMARY KEY(`$idColumn`)")
            .replace(", `SyncId` TEXT NOT NULL DEFAULT '00000000-0000-0000-0000-000000000000'", "")

        val tableColumns =
            database.tableColumns(tableName).filter { it.name != idColumn }.map { it.name }
        val insertColumns = tableColumns
            .map { if (it == "SyncId") idColumn else it }
            .joinToString(",") { "`${it}`" }
        val selectColumns = tableColumns.joinToString(",") { "`${it}`" }
        database.execSQL("DROP TABLE IF EXISTS `${tableName}_tmp`")
        database.execSQL("ALTER TABLE `$tableName` RENAME TO `${tableName}_tmp`")
        database.execSQL(createSQLQuery)
        database.execSQL("INSERT INTO `$tableName` ($insertColumns) SELECT $selectColumns FROM `${tableName}_tmp`")
        database.execSQL("DROP TABLE IF EXISTS `${tableName}_tmp`")
        Log.d("Migration12", "primaryKeyMigration $tableName in ${Date().time - time}ms")
    }
}
