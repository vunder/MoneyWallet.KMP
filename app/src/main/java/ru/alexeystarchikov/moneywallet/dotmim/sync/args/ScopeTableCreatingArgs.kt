package ru.alexeystarchikov.moneywallet.dotmim.sync.args

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncContext
import ru.alexeystarchikov.moneywallet.dotmim.sync.builders.DbScopeType
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator

class ScopeTableCreatingArgs(
    context: SyncContext,
    val scopeName: String,
    val scopeType: DbScopeType
) : ProgressArgs(context) {
    var cancel: Boolean = false

    override val eventId: Int = 7000
    override val message = "Scope Table [$scopeType] Creating."
}

/**
 * Intercept the provider action when a scope table is creating
 */
fun BaseOrchestrator.onScopeTableCreating(action: (ScopeTableCreatingArgs) -> Unit) =
    this.setInterceptor(action)
