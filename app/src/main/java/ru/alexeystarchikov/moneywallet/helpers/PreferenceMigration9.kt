package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ShortcutManager
import android.os.Build
import androidx.appcompat.app.AppCompatActivity
import ru.alexeystarchikov.moneywallet.accountsWidget.AccountsBalanceWidget
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.preferences.ShortcutsHelper
import java.io.File
import java.util.*

object PreferenceMigration9 {
    fun migrate(database: MoneyWalletDatabase, preferences: SharedPreferences, context: Context) {
        mapId(database, preferences, PreferencesHelper.LAST_USED_ACCOUNT_ID, "Account")
        mapId(database, preferences, "last_used_category_id", "Category")
        mapId(database, preferences, "last_used_transfer_account_id", "Account")
        mapId(database, preferences, "last_used_project_id", "Project")

        preferences.getString(PreferencesHelper.ACCOUNTS_ORDER, null)?.let { value ->
            val ids = value.split(",".toRegex()).map { it.toInt() }
            val uuids = ids.map { database.idReferenceDao.get("Account", it) }
            preferences.edit().putString(
                PreferencesHelper.ACCOUNTS_ORDER,
                uuids.filter { it != null && it.isNotEmpty() }.joinToString(",") { it!!.asString() }
            ).apply()
        }

        val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
        prefsDir.list()
            ?.filter { it.startsWith("Report_") }
            ?.map { it.replace(".xml", "") }
            ?.map { context.getSharedPreferences(it, Context.MODE_PRIVATE) }
            ?.forEach { prefs ->
                patchXmlList(database, prefs, "Accounts", "Account")
                patchXmlList(database, prefs, "Categories", "Category")
                patchXmlList(database, prefs, "Projects", "Project")
                patchXmlList(database, prefs, "Receivers", "Receiver")
                patchXmlId(database, prefs, "CurrencyID", "Currency")
                patchXmlId(database, prefs, "AccountID", "Account")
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

    private fun patchXmlList(
        database: MoneyWalletDatabase,
        prefs: SharedPreferences,
        option: String,
        tableName: String
    ) {
        val value = prefs.getString(option, "")
        if (value.isNullOrBlank()) {
            prefs.edit().remove(option).apply()
            return
        }
        val ids = value.split(",".toRegex())
            .map { it.toInt() }
        val uuids = ids.map { database.idReferenceDao.get(tableName, it) }
            .filter { it != null && it.isNotEmpty() }
        if (uuids.isEmpty()) {
            prefs.edit().remove(option).apply()
            return
        }
        prefs.edit().putString(option, uuids.joinToString(",") { it!!.asString() }).apply()
    }

    private fun patchXmlId(
        database: MoneyWalletDatabase,
        prefs: SharedPreferences,
        option: String,
        tableName: String
    ) {
        val id = prefs.getInt(option, -1)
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
        val uuid = database.idReferenceDao.get(table, id)
        setUUID(preferences, option, uuid)
    }

    private fun setUUID(preferences: SharedPreferences, option: String, uuid: UUID?) {
        if (uuid == null || uuid.isEmpty())
            preferences.edit().remove(option).apply()
        else
            preferences.edit().putString(option, uuid.asString()).apply()
    }

    private fun migrateAccountsBalanceWidgets(database: MoneyWalletDatabase, context: Context) {
        val prefs = context.getSharedPreferences(
            AccountsBalanceWidget::class.java.canonicalName,
            AppCompatActivity.MODE_PRIVATE
        )
        prefs.all.map { it.key }.forEach { key -> patchXmlList(database, prefs, key, "Account") }
    }
}
