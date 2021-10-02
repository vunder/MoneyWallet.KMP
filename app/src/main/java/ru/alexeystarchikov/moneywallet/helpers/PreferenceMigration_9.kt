package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.content.SharedPreferences
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import java.io.File
import java.util.*

object PreferenceMigration_9 {
    fun migrate(database: MoneyWalletDatabase, preferences: SharedPreferences, context: Context) {
        mapId(database, preferences, "lastusedaccountid", "Account")
        mapId(database, preferences, "lastusedcategoryid", "Category")
        mapId(database, preferences, "lastusedtransferaccountid", "Account")
        mapId(database, preferences, "lastusedprojectid", "Project")
        mapId(database, preferences, "quickinputaccountid", "Account")

        preferences.getString("accountsorder", null)?.let { value ->
            val ids = value.split("&".toRegex())
                .mapNotNull { it.split("=".toRegex()).lastOrNull() }
                .joinToString(",")
            val uuids = ids.map { database.idReferenceDao.get("Account", it.toString()) }
            preferences.edit().putString("accountsorder", uuids.joinToString(","))
        }

        val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
        prefsDir.list()
            ?.filter { it.startsWith("Report_") }
            ?.map { it.replace(".xml","") }
            ?.map { context.getSharedPreferences(it, Context.MODE_PRIVATE) }
            ?.forEach { prefs ->
                patchXmlList(database, prefs, "Accounts", "Account")
                patchXmlList(database, prefs, "Categories", "Category")
                patchXmlList(database, prefs, "Projects", "Project")
                patchXmlList(database, prefs, "Receivers", "Receiver")
                patchXmlId(database, prefs, "CurrencyID", "Currency")
                patchXmlId(database, prefs, "AccountID", "Account")
            }
    }

    private fun patchXmlList(database: MoneyWalletDatabase, prefs: SharedPreferences, option: String, tableName: String) {
        val value = prefs.getString(option, "")
        if (value.isNullOrBlank()) {
            prefs.edit().remove(option).apply()
            return
        }
        val uuids = value.split(",".toRegex())
            .map { database.idReferenceDao.get(tableName, it) }
            .filter { it != null && it.isNotEmpty() }
        if (uuids.isEmpty()) {
            prefs.edit().remove(option).apply()
            return
        }
        prefs.edit().putString(option, uuids.joinToString(",") { it!!.asString() }).apply()
    }

    private fun patchXmlId(database: MoneyWalletDatabase, prefs: SharedPreferences, option: String, tableName: String) {
        val id = prefs.getInt(option, -1)
        if (id < 0) {
            prefs.edit().remove(option).apply()
            return
        }
        val uuid = database.idReferenceDao.get(tableName, id.toString())
        if (uuid == null || uuid.isEmpty()) {
            prefs.edit().remove(option).apply()
            return
        }
        prefs.edit().putUUID(option, uuid).apply()
    }

    private fun mapId(
        database: MoneyWalletDatabase,
        preferences: SharedPreferences,
        option: String,
        table: String
    ) {
        val id = preferences.getInt(option, -1)
        if (id == -1)
            return
        val uuid = database.idReferenceDao.get(table, id.toString())
        setUUID(preferences, option, uuid)
    }

    private fun setUUID(preferences: SharedPreferences, option: String, uuid: UUID?) {
        if (uuid == null || uuid.isEmpty())
            preferences.edit().remove(option).apply()
        else
            preferences.edit().putString(option, uuid.asString()).apply()
    }
}
