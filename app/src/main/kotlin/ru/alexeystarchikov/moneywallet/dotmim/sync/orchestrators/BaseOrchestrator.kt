package ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators

import ru.alexeystarchikov.moneywallet.dotmim.sync.CoreProvider
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncOptions
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup

abstract class BaseOrchestrator(
        protected var provider: CoreProvider,
        protected var options: SyncOptions,
        protected var setup: SyncSetup,
        protected var scopeName: String = SyncOptions.DefaultScopeName
) {
}
