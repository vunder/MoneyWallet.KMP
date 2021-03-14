package ru.alexeystarchikov.moneywallet.dotmim.sync

import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.RemoteOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup

class SyncAgent(
        val clientProvider: CoreProvider,
        private val remoteOrchestrator: RemoteOrchestrator,
        val options: SyncOptions,
        val setup: SyncSetup,
        private val scopeName: String = SyncOptions.DefaultScopeName
) {
        private lateinit var localOrchestrator: LocalOrchestrator

    init {
        remoteOrchestrator.options = options
        remoteOrchestrator.setup = setup
        remoteOrchestrator.scopeName = scopeName
        localOrchestrator = LocalOrchestrator(clientProvider)
    }
}
