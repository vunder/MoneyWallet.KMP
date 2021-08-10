package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup

class SchemaLoadingArgs(
    context: SyncContext,

    /**
     * Gets the Setup to be load.
     */
    val setup: SyncSetup
) : ProgressArgs(context) {
    override val message: String = "Loading Schema For ${this.setup.tables.size} Tables."
    override val eventId: Int = 6000
}

/**
 * Intercept the provider when schema is loading
 */
fun BaseOrchestrator.onSchemaLoading(action: (SchemaLoadingArgs) -> Unit) =
    this.setInterceptor(action)
