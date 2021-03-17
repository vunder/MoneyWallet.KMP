package ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite

import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbTableBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.ParserName
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncTable
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup

class SqliteTableBuilder(
        tableDescription: SyncTable,
        tableName: ParserName,
        trackingTableName: ParserName,
        setup: SyncSetup
) : DbTableBuilder(tableDescription, tableName, trackingTableName, setup) {
}
