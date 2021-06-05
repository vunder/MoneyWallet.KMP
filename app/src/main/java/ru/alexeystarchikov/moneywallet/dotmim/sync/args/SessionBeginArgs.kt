package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext

/**
 * Event args generated during BeginSession stage
 */
class SessionBeginArgs(
        context: SyncContext
) : ProgressArgs(context) {
    override val source: String
        get() = context.sessionId.toString()

    override val message: String
        get() = "Session Begins."

    override val eventId: Int
        get() = 100
}
