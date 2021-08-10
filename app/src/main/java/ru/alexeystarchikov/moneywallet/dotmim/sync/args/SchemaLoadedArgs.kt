package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet

class SchemaLoadedArgs(
    context: SyncContext,

    /**
     * Gets the schema loaded.
     */
    val schema: SyncSet
) : ProgressArgs(context) {
    override val message: String = "Schema Loaded For ${this.schema.tables.size} Tables."
    override val eventId: Int = 6050
}

/**
 * Intercept the provider when schema is loaded
 */
fun BaseOrchestrator.onSchemaLoaded(action: (SchemaLoadedArgs) -> Unit) =
    this.setInterceptor(action)
