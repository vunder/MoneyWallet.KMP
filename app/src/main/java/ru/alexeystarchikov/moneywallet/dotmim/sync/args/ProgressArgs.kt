package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import java.text.NumberFormat
import java.util.*
import kotlin.math.round

open class ProgressArgs(
        /**
         * Gets the current context
         */
        val context: SyncContext,

        ) {
    /**
     * Gets or Sets an arbitrary args you can use for you own purpose
     */
    val hint: String = ""

    /**
     * Gets the args type
     */
    val typeName: String
        get() = this::class.java.name

    /**
     * return a global message about current progress
     */
    open val message: String
        get() = ""

    /**
     * return the progress initiator source
     */
    open val source: String
        get() = ""

    /**
     * Gets the event id, used for logging purpose
     */
    open val eventId: Int
        get() = 1

    /**
     * Gets the overall percentage progress
     */
    val progressPercentage: Double
        get() = this.context.progressPercentage

    /**
     * Gets the overall string percentage progress
     */
    val progressPercentageString: String
        get() = NumberFormat.getPercentInstance(Locale.getDefault()).format(this.context.progressPercentage)

    override fun toString(): String =
            if (message.isNotBlank()) message else super.toString()
}
