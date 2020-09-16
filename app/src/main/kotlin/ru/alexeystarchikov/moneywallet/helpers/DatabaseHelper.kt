package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabase.CursorFactory
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Dao.migrations.*

object DatabaseHelper {
    @JvmStatic
    fun checkDatabase(context: Context, databaseName: String): Boolean {
        var result: Boolean
        val helper = DbHelper(context, databaseName, null, 10)
        val database = helper.writableDatabase
        var isAndroidDb: Boolean
        // Is there Android migration info
        database.rawQuery("select * from sqlite_master where name='room_master_table '", null).use { cursor -> isAndroidDb = cursor.moveToNext() }
        if (!isAndroidDb) {
            database.execSQL("pragma user_version=0")
            var version = 0
            // Is there such column
            var hasAndroidVersionColumn = false
            database.rawQuery("pragma table_info('Version')", null).use { cursor ->
                while (cursor.moveToNext())
                    hasAndroidVersionColumn = hasAndroidVersionColumn || cursor.getString(1) == "AndroidVersion"
            }
            if (hasAndroidVersionColumn)
                database.rawQuery("SELECT AndroidVersion FROM Version ORDER BY VersionID DESC LIMIT 1", null).use { cursor ->
                    version = if (cursor.moveToNext()) cursor.getInt(0) else 0
                }
            val wrapper = SupportSQLiteDatabaseWrapper(database)
            var tmpResult: Boolean? = null
            val migrations = arrayOf(
                    Migration2.MIGRATION,
                    Migration3.MIGRATION,
                    Migration4.MIGRATION,
                    Migration5.MIGRATION,
                    Migration6.MIGRATION,
                    Migration7.MIGRATION,
                    Migration8.MIGRATION,
                    Migration9.MIGRATION,
                    Migration10.MIGRATION
            ).filter { migration -> version == 0 || migration.startVersion >= version }
            migrations.forEach { migration ->
                if ((version == 0 || migration.startVersion >= version) && tmpResult != false) {
                    val stepResult = runMigration(migration, wrapper)
                    if (tmpResult == null) {
                        if (stepResult)
                            tmpResult = stepResult
                    } else {
                        tmpResult = tmpResult!! && stepResult
                    }
                }
            }
            result = migrations.isEmpty() || (tmpResult ?: false)
        } else {
            result = true
        }
        database.close()
        helper.close()
        if (result) {
            try {
                val db = MoneyWalletDatabase.createInstance(context, databaseName)
                val d = db.openHelper.writableDatabase
                d.query("SELECT * FROM Account").use { cursor -> cursor.moveToNext() }
                db.close()
            } catch (exception: Exception) {
                CrashesHelper.logError(exception, "DatabaseHelper.checkDatabase")
                result = false
            }
        }
        return result
    }

    private fun runMigration(migration: Migration, database: SupportSQLiteDatabase): Boolean {
        database.beginTransaction()
        val result: Boolean = try {
            migration.migrate(database)
            database.setTransactionSuccessful()
            true
        } catch (ignored: Exception) {
            false
        }
        database.endTransaction()
        return result
    }

    internal class DbHelper(context: Context?, name: String?, factory: CursorFactory?, version: Int) : SQLiteOpenHelper(context, name, factory, version) {
        override fun onCreate(db: SQLiteDatabase) {}
        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    }

    const val newGuidSql: String = "select substr(u,1,8)||'-'||substr(u,9,4)||'-4'||substr(u,13,3)|| '-'||v||substr(u,17,3)||'-'||substr(u,21,12) from (select upper(hex(randomblob(16))) as u, substr('89ab',abs(random()) % 4 + 1, 1) as v)"
}