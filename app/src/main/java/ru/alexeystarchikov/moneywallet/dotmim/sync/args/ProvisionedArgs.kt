package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncProvision
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet
import java.util.*

class ProvisionedArgs(
    context: SyncContext,
    val provision: EnumSet<SyncProvision>,
    val schema: SyncSet
) : ProgressArgs(context) {
    override val message: String
        get() = "Provisioned ${schema.tables.size} Tables. Provision:${provision}."

    override val eventId: Int
        get() = 5050
}


/**
 * Intercept the provider after it has provisioned a database
 */
fun BaseOrchestrator.onProvisioned(action: (ProvisionedArgs) -> Unit) =
    this.setInterceptor(action)
