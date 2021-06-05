package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet

class SchemaLoadedArgs(
        context: SyncContext,

        /**
         * Gets the schema loaded.
         */
        val schema: SyncSet
) : ProgressArgs(context) {
    override val message: String
        get() = "Schema Loaded For ${this.schema.tables.size} Tables."
    
    override val eventId: Int
        get() = 6050
}
