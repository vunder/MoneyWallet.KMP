package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext

/**
 * Event args generated during EndSession stage
 */
class SessionEndArgs(
        context: SyncContext
) : ProgressArgs(context) {
    override val source: String
        get() = context.sessionId.toString()

    override val message: String
        get() = "Session Ended."

    override val eventId: Int
        get() = 200
}
