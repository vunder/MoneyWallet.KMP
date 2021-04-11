package ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators

import ru.alexeystarchikov.moneywallet.dotmim.sync.CoreProvider
import ru.alexeystarchikov.moneywallet.dotmim.sync.Progress
import ru.alexeystarchikov.moneywallet.dotmim.sync.args.ProgressArgs
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncOptions
import ru.alexeystarchikov.moneywallet.dotmim.sync.Tuple
import ru.alexeystarchikov.moneywallet.dotmim.sync.batch.BatchInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.ConflictResolutionPolicy
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesApplied
import ru.alexeystarchikov.moneywallet.dotmim.sync.messages.DatabaseChangesSelected
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ScopeInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.scopes.ServerScopeInfo
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncSet
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup

abstract class RemoteOrchestrator(
        provider: CoreProvider,
        options: SyncOptions,
        setup: SyncSetup,
        scopeName: String = SyncOptions.DefaultScopeName
) : BaseOrchestrator(provider, options, setup, scopeName) {
    abstract suspend fun ensureSchema(progress: Progress<ProgressArgs>?): ServerScopeInfo
    abstract suspend fun getServerScope(progress: Progress<ProgressArgs>?): ServerScopeInfo
    abstract suspend fun getSnapshot(schema: SyncSet? = null, progress: Progress<ProgressArgs>? = null): Triple<Long, BatchInfo?, DatabaseChangesSelected>

    /**
     * Apply changes on remote provider
     */
    abstract suspend fun applyThenGetChanges(scope: ScopeInfo, clientBatchInfo: BatchInfo?,
                                     progress: Progress<ProgressArgs>?
    ): Tuple<Long, BatchInfo, ConflictResolutionPolicy, DatabaseChangesApplied?, DatabaseChangesSelected?>
}
