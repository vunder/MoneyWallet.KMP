package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncProvision
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet
import java.util.*

class DeprovisionedArgs(
        context: SyncContext,
        val provision: EnumSet<SyncProvision>,
        val schema: SyncSet
) : ProgressArgs(context) {
    override val message: String
        get() = "Deprovisioned ${schema.tables.size} Tables. Provision:{Provision}."

    override val eventId: Int
        get() = 5150
}
