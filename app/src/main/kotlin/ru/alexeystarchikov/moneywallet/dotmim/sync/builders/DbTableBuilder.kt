package ru.alexeystarchikov.moneywallet.dotmim.sync.builders

import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncTable
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup

abstract class DbTableBuilder(
        protected val tableDescription: SyncTable,
        protected val tableName: ParserName,
        protected val trackingTableName: ParserName,
        protected val setup: SyncSetup
) {
}
