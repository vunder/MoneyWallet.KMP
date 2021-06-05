package ru.alexeystarchikov.moneywallet.dotmim.sync.builders

import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncColumn
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncTable

abstract class DbBuilder {
    abstract fun ensureDatabase()
    abstract fun ensureTable(tableName: String, schemaName: String): SyncTable
}
