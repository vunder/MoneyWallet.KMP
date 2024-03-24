package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ShortcutManager
import android.os.Build
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.alexeystarchikov.moneywallet.accountsWidget.AccountsBalanceWidget
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.ShortcutsHelper
import java.io.File
import java.util.*

object PreferenceMigration9 {
    fun migrate(database: MoneyWalletDatabase, preferences: SharedPreferences, context: Context) {
        mapId(database, preferences, PreferencesHelper.LAST_USED_ACCOUNT_ID, "Account")
        mapId(database, preferences, "last_used_category_id", "Category")
        mapId(database, preferences, "last_used_transfer_account_id", "Account")
        mapId(database, preferences, "last_used_project_id", "Project")

        preferences.getString(PreferencesHelper.ACCOUNTS_ORDER, null)?.let { value ->
            val time = Date().time
            val items = value.split(",".toRegex())
            if (!items.any() || items.first().toIntOrNull() == null)
                return@let

            val with = items.joinToString(", ")
            val sql =
                "SELECT SyncId, Id FROM IdReference WHERE TableName='Account' AND Id IN ($with)"
            val uuids = database.query(sql, null).use { cursor ->
                val table = hashMapOf<Int, String>()
                while (cursor.moveToNext())
                    table[cursor.getInt(1)] = cursor.getString(0)
                items
                    .mapNotNull { it.toIntOrNull() }
                    .mapNotNull { table[it] }
            }
            preferences.edit().putString(
                PreferencesHelper.ACCOUNTS_ORDER,
                uuids.joinToString(",")
            ).apply()
            Log.d("PreferenceMigration9", "ACCOUNTS_ORDER in ${Date().time - time}ms")
        }

        val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
        prefsDir.list()
            ?.filter { it.startsWith("Report_") }
            ?.map { it.replace(".xml", "") }
            ?.map { Pair(context.getSharedPreferences(it, Context.MODE_PRIVATE), it) }
            ?.forEach { prefs ->
                val time = Date().time
                patchXmlList(database, prefs.first, "Accounts", "Account")
                patchXmlList(database, prefs.first, "Categories", "Category")
                patchXmlList(database, prefs.first, "Projects", "Project")
                patchXmlList(database, prefs.first, "Receivers", "Receiver")
                patchXmlId(database, prefs.first, "CurrencyID", "Currency")
                patchXmlId(database, prefs.first, "AccountID", "Account")
                Log.d("PreferenceMigration9", "report ${prefs.second} in ${Date().time - time}ms")
            }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            val shortcutManager = context.getSystemService(ShortcutManager::class.java)
            val shortcuts = shortcutManager.dynamicShortcuts.toList()
            shortcuts.filter { it.intent != null }
                .forEach { shortcut -> ShortcutsHelper.migrateUUID(shortcut.intent!!, database) }
            shortcutManager.updateShortcuts(shortcuts)
        }

        migrateAccountsBalanceWidgets(database, context)
    }

    fun patchReportXmlList(
        database: SupportSQLiteDatabase,
        value: String,
        keyName: String,
        tableName: String
    ): String {
        var result = value
        val nameIndex = result.indexOf("<Name>$keyName</Name>")
        if (nameIndex >= 0) {
            var endIndex = result.indexOf("</ContainerValue>", nameIndex)
            var t1 = result.indexOf("ArrayOfInt", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return result
            result = result.substring(0, t1) +
                    "ArrayOfGuid" +
                    result.substring(t1 + 10)
            endIndex = result.indexOf("</ContainerValue>", nameIndex)
            t1 = result.indexOf("ArrayOfInt", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return result
            result = result.substring(0, t1) +
                    "ArrayOfGuid" +
                    result.substring(t1 + 10)

            t1 = result.indexOf("&lt;int&gt;", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return result
            var t2 = result.indexOf("&lt;/ArrayOfGuid&gt;", t1 + 1)
            if (t2 < 0 || t2 >= endIndex)
                return result
            val itemsString = result.substring(t1, t2)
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
            result = result.substring(0, t1) +
                    newValue +
                    result.substring(t2)

            endIndex = result.indexOf("</ContainerValue>", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return result
            t1 = result.indexOf("<ValueType>", nameIndex)
            if (t2 < 0 || t2 >= endIndex)
                return result
            t2 = result.indexOf("</ValueType>", nameIndex)
            result = result.substring(0, t1) +
                    "<ValueType>System.Guid[]" +
                    result.substring(t2)
        }

        return result
    }

    fun patchReportXmlId(
        database: SupportSQLiteDatabase,
        value: String,
        keyName: String,
        tableName: String
    ): String {
        var result = value
        val nameIndex = result.indexOf("<Name>$keyName</Name>")
        if (nameIndex >= 0) {
            var endIndex = result.indexOf("</ContainerValue>", nameIndex)
            var t1 = result.indexOf("&lt;int&gt;", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return result
            var t2 = result.indexOf("</Value>", nameIndex)
            if (t1 < 0 || t2 >= endIndex)
                return result
            val id = result.substring(t1 + 11, t2 - 12)
            val uuid = getSyncId(database, tableName, id)
            result = result.substring(0, t1) +
                    "&lt;guid&gt;$uuid&lt;/guid&gt;" +
                    result.substring(t2)
            endIndex = result.indexOf("</ContainerValue>", nameIndex)
            t1 = result.indexOf("<ValueType>", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return result
            t2 = result.indexOf("</ValueType>", t1 + 1)
            if (t1 < 0 || t2 >= endIndex)
                return result
            result = result.substring(0, t1) +
                    "<ValueType>System.Guid" +
                    result.substring(t2)
        }
        return result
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

    private fun patchXmlList(
        database: MoneyWalletDatabase,
        prefs: SharedPreferences,
        option: String,
        tableName: String
    ) {
        val time = Date().time
        val value = prefs.getString(option, "")
        if (value.isNullOrBlank()) {
            prefs.edit().remove(option).apply()
            return
        }
        val items = value.split(",".toRegex())
            .filter { it.isNotBlank() }
        if (!items.any() || items.first().toIntOrNull() == null)
            return

        val with = items.joinToString(", ")
        val sql =
            "SELECT SyncId, Id FROM IdReference WHERE TableName='$tableName' AND Id IN ($with)"
        val uuids = database.query(sql, null).use { cursor ->
            val table = hashMapOf<Int, String>()
            while (cursor.moveToNext())
                table[cursor.getInt(1)] = cursor.getString(0)
            items
                .mapNotNull { it.toIntOrNull() }
                .mapNotNull { table[it] }
        }
        prefs.edit().apply {
            if (uuids.isEmpty()) {
                remove(option)
            } else {
                putString(option, uuids.joinToString(","))
            }
            apply()
        }
        Log.d("PreferenceMigration9", "patchXmlList $option in ${Date().time - time}ms")
    }

    private fun patchXmlId(
        database: MoneyWalletDatabase,
        prefs: SharedPreferences,
        option: String,
        tableName: String
    ) {
        val time = Date().time
        val id = try {
            prefs.getInt(option, -1)
        } catch (e: ClassCastException) {
            return
        }
        if (id < 0) {
            prefs.edit().remove(option).apply()
            return
        }
        val uuid = database.idReferenceDao.get(tableName, id)
        if (uuid == null || uuid.isEmpty()) {
            prefs.edit().remove(option).apply()
            return
        }
        prefs.edit().putUUID(option, uuid).apply()
        Log.d("PreferenceMigration9", "patchXmlId $option in ${Date().time - time}ms")
    }

    private fun mapId(
        database: MoneyWalletDatabase,
        preferences: SharedPreferences,
        option: String,
        table: String
    ) {
        val time = Date().time
        val id = try {
            preferences.getInt(option, -1)
        } catch (e: ClassCastException) {
//            CrashesHelper.logError(
//                e,
//                "PreferenceMigration9.mapId",
//                mutableMapOf(
//                    "option" to option,
//                    "possible_value" to (preferences.getString(option, "") ?: "")
//                )
//            )
            -1
        }
        if (id == -1)
            return
        val uuid = database.idReferenceDao.get(table, id)
        setUUID(preferences, option, uuid)
        Log.d("PreferenceMigration9", "mapId $option in ${Date().time - time}ms")
    }

    private fun setUUID(preferences: SharedPreferences, option: String, uuid: UUID?) {
        if (uuid == null || uuid.isEmpty())
            preferences.edit().remove(option).apply()
        else
            preferences.edit().putUUID(option, uuid).apply()
    }

    private fun migrateAccountsBalanceWidgets(database: MoneyWalletDatabase, context: Context) {
        val prefs = context.getSharedPreferences(
            AccountsBalanceWidget::class.java.canonicalName,
            AppCompatActivity.MODE_PRIVATE
        )
        prefs.all.map { it.key }.forEach { key -> patchXmlList(database, prefs, key, "Account") }
    }
}
