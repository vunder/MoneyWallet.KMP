package ru.alexeystarchikov.moneywallet.dotmim.sync.web.client

import ru.alexeystarchikov.moneywallet.dotmim.sync.CoreProvider
import ru.alexeystarchikov.moneywallet.dotmim.sync.DbSyncAdapter
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbMetadata
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbScopeBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbTableBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncTable
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup

class FancyCoreProvider : CoreProvider() {
    override fun getScopeBuilder(scopeInfoTableName: String): DbScopeBuilder {
        TODO("Not yet implemented")
    }

    override fun getDatabaseBuilder(): DbBuilder {
        TODO("Not yet implemented")
    }

    override fun getTableBuilder(tableDescription: SyncTable, setup: SyncSetup): DbTableBuilder {
        TODO("Not yet implemented")
    }

    override fun getProviderTypeName(): String {
        TODO("Not yet implemented")
    }

    override fun getMetadata(): DbMetadata {
        TODO("Not yet implemented")
    }

    override fun getSyncAdapter(tableDescription: SyncTable, setup: SyncSetup): DbSyncAdapter {
        TODO("Not yet implemented")
    }
}
