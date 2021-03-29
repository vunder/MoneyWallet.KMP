package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext

/**
 * Represents a request made to the server to get the server scope info
 */
class HttpGettingSchemaRequestArgs(
        context: SyncContext,
        val host:String
):ProgressArgs(context) {
    override val message: String
        get() = "Getting Server Schema. Scope Name:${this.context.scopeName}."

    override val eventId: Int
        get() = 20200
}
