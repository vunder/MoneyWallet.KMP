package ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import ru.alexeystarchikov.moneywallet.dotmim.sync.CoreProvider
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbScopeBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbTableBuilder
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper

class SqliteSyncProvider(context: Context, databaseName: String, version: Int) : CoreProvider() {
    private val helper = DatabaseHelper.DbHelper(context, databaseName, null, version)
    private val database = helper.writableDatabase

    fun done() {
        database.close()
        helper.close()
    }

    override fun getScopeBuilder(scopeInfoTableName: String): DbScopeBuilder =
            SqliteScopeBuilder(scopeInfoTableName, helper.writableDatabase)

    override fun getDatabaseBuilder(): DbBuilder =
            SqliteBuilder()

    internal class DbHelper(context: Context?, name: String?, factory: SQLiteDatabase.CursorFactory?, version: Int) : SQLiteOpenHelper(context, name, factory, version) {
        override fun onCreate(db: SQLiteDatabase) {}
        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    }
}
