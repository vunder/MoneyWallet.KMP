package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ServerScopeInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet

class HttpGettingSchemaResponseArgs(
    val serverScopeInfo: ServerScopeInfo,
    val schema: SyncSet,
    context: SyncContext,
    val host: String
) : ProgressArgs(context) {
    override val message: String =
        "Received Schema From Server. Tables Count:${this.schema.tables.size}."

    override val source: String =
        this.host

    override val eventId: Int =
        20250
}

/**
 * Intercept the provider when an http call to get schema is done
 */
fun BaseOrchestrator.onHttpGettingSchemaResponse(action: (HttpGettingSchemaResponseArgs) -> Unit) =
    this.setInterceptor(action)
