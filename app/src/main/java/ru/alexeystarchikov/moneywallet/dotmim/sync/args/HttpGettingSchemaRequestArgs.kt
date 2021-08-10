package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator

/**
 * Represents a request made to the server to get the server scope info
 */
class HttpGettingSchemaRequestArgs(
    context: SyncContext,
    val host: String
) : ProgressArgs(context) {
    override val message: String =
        "Getting Server Schema. Scope Name:${this.context.scopeName}."

    override val eventId: Int =
        20200

    override val source: String =
        this.host
}

/**
 * Intercept the provider when an http call is about to be made to get server schema
 */
fun BaseOrchestrator.onHttpGettingSchemaRequest(action: (HttpGettingSchemaRequestArgs) -> Unit) =
    this.setInterceptor(action)
