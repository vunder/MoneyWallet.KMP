package ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncOptions
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup

abstract class RemoteOrchestrator : BaseOrchestrator() {
    lateinit var options: SyncOptions
    lateinit var setup: SyncSetup
    lateinit var scopeName: String
}
