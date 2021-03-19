package ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite

import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncColumn
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncTable

class SqliteBuilder: DbBuilder() {
    override fun ensureDatabase() {
        TODO("Not yet implemented")
    }

    override fun ensureTable(tableName: String, schemaName: String): SyncTable =
            SyncTable(tableName, schemaName)
}
