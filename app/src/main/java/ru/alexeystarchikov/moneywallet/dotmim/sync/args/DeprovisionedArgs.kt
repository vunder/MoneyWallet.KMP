package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncProvision
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet
import java.util.*

class DeprovisionedArgs(
    context: SyncContext,
    val provision: EnumSet<SyncProvision>,
    val schema: SyncSet
) : ProgressArgs(context) {
    override val message: String
        get() = "Deprovisioned ${schema.tables.size} Tables. Provision: $provision."

    override val eventId: Int
        get() = 5150
}


/**
 * Intercept the provider after it has deprovisioned a database
 */
fun BaseOrchestrator.onDeprovisioned(action: (DeprovisionedArgs) -> Unit) =
    this.setInterceptor(action)
