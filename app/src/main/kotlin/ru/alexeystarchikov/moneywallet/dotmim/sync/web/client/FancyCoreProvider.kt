package ru.alexeystarchikov.moneywallet.dotmim.sync.web.client

import ru.alexeystarchikov.moneywallet.dotmim.sync.CoreProvider
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbScopeBuilder

class FancyCoreProvider : CoreProvider() {
    override fun getScopeBuilder(scopeInfoTableName: String): DbScopeBuilder {
        TODO("Not yet implemented")
    }

    override fun getDatabaseBuilder(): DbBuilder {
        TODO("Not yet implemented")
    }
}
