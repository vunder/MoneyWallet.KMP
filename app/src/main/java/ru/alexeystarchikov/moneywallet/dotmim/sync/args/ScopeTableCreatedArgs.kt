package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbScopeType
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator

class ScopeTableCreatedArgs(
    context: SyncContext,
    val scopeName: String,
    val scopeType: DbScopeType
) : ProgressArgs(context) {
    override val eventId: Int = 7050
    override val message: String = "Scope Table [$scopeType] Created."
}

/**
 * Intercept the provider action when a scope table is created
 */
fun BaseOrchestrator.onScopeTableCreated(action: (ScopeTableCreatedArgs) -> Unit) =
    this.setInterceptor(action)
