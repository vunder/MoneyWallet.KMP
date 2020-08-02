package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabase.CursorFactory
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Dao.migrations.Migration_1_2
import ru.alexeystarchikov.moneywallet.Dao.migrations.Migration_2_3

object DatabaseHelper {
    fun checkDatabase(context: Context?, databaseName: String?): Boolean {
        var result: Boolean
        val helper = DbHelper(context, databaseName, null, 3)
        val database = helper.writableDatabase
        var isAndroidDb = false
        database.rawQuery("select * from sqlite_master where name='room_master_table '", null).use { cursor -> isAndroidDb = cursor.moveToNext() }
        result = if (!isAndroidDb) {
            val wrapper = SupportSQLiteDatabaseWrapper(database)
            runMigration(Migration_1_2.MIGRATION, wrapper)
            runMigration(Migration_2_3.MIGRATION, wrapper)
        } else {
            true
        }
        database.close()
        helper.close()
        if (result) {
            try {
                val db = MoneyWalletDatabase.createInstance(context, databaseName)
                val d = db.openHelper.writableDatabase
                d.query("SELECT * FROM Account").use { cursor -> cursor.moveToNext() }
                db.close()
            } catch (ignored: Exception) {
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
}