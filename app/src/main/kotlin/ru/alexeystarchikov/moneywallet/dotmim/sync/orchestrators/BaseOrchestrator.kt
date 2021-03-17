package ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators

import ru.alexeystarchikov.moneywallet.dotmim.sync.CoreProvider
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncOptions
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbScopeBuilder
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncProvision
import ru.alexeystarchikov.moneywallet.dotmim.sync.manager.DbRelationDefinition
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.*
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SetupTable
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

    fun getTableBuilder(tableDescription: SyncTable, setup: SyncSetup) =
            this.provider.getTableBuilder(tableDescription, setup)

    fun provision(schema: SyncSet, provision: EnumSet<SyncProvision>, overwrite: Boolean = false): SyncSet =
            internalProvision(getContext(), schema, provision, overwrite)

    fun internalProvision(ctx: SyncContext, schema: SyncSet, provision: EnumSet<SyncProvision>, overwrite: Boolean = false): SyncSet {
        val builder = this.provider.getDatabaseBuilder()

        builder.ensureDatabase()

        var localSchema = schema
        if (localSchema.hasTables && !localSchema.hasColumns)
            localSchema = internalGetSchema(ctx)

        val scopeBuilder = getScopeBuilder(options.scopeInfoTableName)

        return localSchema
    }

    private fun internalGetSchema(context: SyncContext): SyncSet {
        val schema = SyncSet(SyncTables(), SyncRelations(), SyncFilters()).apply {
            tables.schema = this
            relations.schema = this
            filters.schema = this
        }
        this.setup.filters.forEach { schema.filters.add(it) }
        val relations = ArrayList<DbRelationDefinition>(20)
        this.setup.tables.forEach { setupTable->
            internalGetTableSchema(context, setupTable)
        }

        return schema
    }

    private fun internalGetTableSchema(context: SyncContext, setupTable: SetupTable) {
        val syncTable = this.provider.getDatabaseBuilder().ensureTable(setupTable.tableName, setupTable.schemaName)

        val tableBuilder = getTableBuilder(syncTable, this.setup)
    }
}
