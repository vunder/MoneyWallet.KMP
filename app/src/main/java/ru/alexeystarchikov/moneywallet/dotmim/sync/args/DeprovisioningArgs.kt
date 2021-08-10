package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncProvision
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet
import java.util.*

class DeprovisioningArgs(
    context: SyncContext,

    /**
     * Get the provision type (Flag enum)
     */
    val provision: EnumSet<SyncProvision>,

    /**
     * Gets the schema to be applied in the database
     */
    val schema: SyncSet
) : ProgressArgs(context) {
    override val message: String =
        "Deprovisioning ${schema.tables.size} Tables. Provision:$provision."
    override val eventId: Int = 5100
}

/**
 * Intercept the provider before it begins a database deprovisioning
 */
fun BaseOrchestrator.onDeprovisioning(action: (DeprovisioningArgs) -> Unit) =
    this.setInterceptor(action)
