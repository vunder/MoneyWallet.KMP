package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncProvision
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet
import java.util.*

class ProvisioningArgs(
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
    override val message: String
        get() = "Provisioning ${schema.tables.size} Tables. Provision:${provision}."

    override val eventId: Int
        get() = 5000
}

/**
 * Intercept the provider before it begins a database provisioning
 */
fun BaseOrchestrator.onProvisioning(action: (ProvisioningArgs) -> Unit) =
    this.setInterceptor(action)
