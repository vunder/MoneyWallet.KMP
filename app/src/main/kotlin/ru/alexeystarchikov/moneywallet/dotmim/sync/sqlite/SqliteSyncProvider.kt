package ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import ru.alexeystarchikov.moneywallet.dotmim.sync.CoreProvider
import ru.alexeystarchikov.moneywallet.dotmim.sync.DbSyncAdapter
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.*
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncTable
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper

class SqliteSyncProvider(context: Context, databaseName: String, version: Int) : CoreProvider() {
    private val helper = DbHelper(context, databaseName, null, version)
    private val database = helper.writableDatabase
    private lateinit var metadata: DbMetadata

    fun done() {
        database.close()
        helper.close()
    }

    override fun getScopeBuilder(scopeInfoTableName: String): DbScopeBuilder =
            SqliteScopeBuilder(scopeInfoTableName, helper.writableDatabase)

    override fun getDatabaseBuilder(): DbBuilder =
            SqliteBuilder()

    override fun getTableBuilder(tableDescription: SyncTable, setup: SyncSetup): DbTableBuilder {
        val pair = getParsers(tableDescription, setup)
        val tableBuilder = SqliteTableBuilder(tableDescription, pair.first, pair.second, setup, database)
        return tableBuilder
    }

    override fun getProviderTypeName(): String =
            ProviderType

    override fun getMetadata(): DbMetadata {
        if (!::metadata.isInitialized)
            metadata = SqliteDbMetadata()
        return metadata
    }

    override fun getSyncAdapter(tableDescription: SyncTable, setup: SyncSetup): DbSyncAdapter {
        val (tableName, trackingTable) = getParsers(tableDescription, setup)
        val adapter = SqliteSyncAdapter(tableDescription, tableName, trackingTable, setup, this.database)
        return adapter
    }

    private fun getParsers(tableDescription: SyncTable, setup: SyncSetup): Pair<ParserName, ParserName> {
        val tableAndPrefixName = tableDescription.tableName
        val originalTableName = ParserName.parse(tableDescription)

        val pref = if (setup.trackingTablesPrefix.isNotBlank()) setup.trackingTablesPrefix else ""
        var suf = if (setup.trackingTablesSuffix.isNotBlank()) setup.trackingTablesSuffix else ""

        if (pref.isBlank() && suf.isBlank())
            suf = "_tracking"

        val trackingTableName = ParserName.parse("$pref$tableAndPrefixName$suf")

        return Pair(originalTableName, trackingTableName)
    }

    internal class DbHelper(context: Context?, name: String?, factory: SQLiteDatabase.CursorFactory?, version: Int) : SQLiteOpenHelper(context, name, factory, version) {
        override fun onCreate(db: SQLiteDatabase) {}
        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    }

    companion object {
        val ProviderType: String
            get() = "SqliteSyncProvider, Dotmim.Sync.Sqlite.SqliteSyncProvider"
    }
}
