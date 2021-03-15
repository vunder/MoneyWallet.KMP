package ru.alexeystarchikov.moneywallet.dotmim.sync.web.client

import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncOptions
import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.RemoteOrchestrator
import ru.alexeystarchikov.moneywallet.dotmim.sync.serialization.Converter
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.DotmimService

class WebClientOrchestrator(
        private val service: DotmimService,
        private val converter: Converter? = null
) : RemoteOrchestrator(FancyCoreProvider(), SyncOptions(), SyncSetup()) {
}
