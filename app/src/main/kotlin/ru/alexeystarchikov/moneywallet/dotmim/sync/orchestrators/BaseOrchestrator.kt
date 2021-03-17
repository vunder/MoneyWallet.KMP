package ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators

import ru.alexeystarchikov.moneywallet.dotmim.sync.CoreProvider
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncOptions
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbScopeBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncProvision
import ru.alexeystarchikov.moneywallet.dotmim.sync.manager.DbRelationDefinition
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncFilters
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncRelations
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncTables
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup
import java.util.*

abstract class BaseOrchestrator(
        protected var provider: CoreProvider,
        var options: SyncOptions,
        var setup: SyncSetup,
        var scopeName: String = SyncOptions.DefaultScopeName
) {
    var syncContext: SyncContext? = null
    var startTime: Long? = null

    protected fun getContext(): SyncContext {
        return syncContext ?: SyncContext(
                sessionId = UUID.randomUUID(),
                scopeName = this.scopeName
        )
    }

    fun getScopeBuilder(scopeInfoTableName: String): DbScopeBuilder =
            this.provider.getScopeBuilder(scopeInfoTableName)

    fun provision(schema: SyncSet, provision: EnumSet<SyncProvision>, overwrite: Boolean = false): SyncSet =
            InternalProvision(getContext(), schema, provision, overwrite)

    fun InternalProvision(ctx: SyncContext, schema: SyncSet, provision: EnumSet<SyncProvision>, overwrite: Boolean = false): SyncSet {
        val builder = this.provider.getDatabaseBuilder()

        builder.ensureDatabase()

        var schema = schema
        if (schema.hasTables && !schema.hasColumns)
            schema = internalGetSchema(ctx)

        val scopeBuilder = getScopeBuilder(options.scopeInfoTableName)

        return schema
    }

    private fun internalGetSchema(context: SyncContext): SyncSet {
        val schema = SyncSet(SyncTables(), SyncRelations(), SyncFilters()).apply {
            tables.schema = this
            relations.schema = this
            filters.schema = this
        }
        this.setup.filters.forEach { schema.filters.add(it) }
        val relations = ArrayList<DbRelationDefinition>(20)
        this.setup.tables.forEach { setupTable-> }

        return schema
    }
}
