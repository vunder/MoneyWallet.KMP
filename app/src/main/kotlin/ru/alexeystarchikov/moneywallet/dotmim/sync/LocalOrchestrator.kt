package ru.alexeystarchikov.moneywallet.dotmim.sync

import ru.alexeystarchikov.moneywallet.dotmim.sync.orchestrators.BaseOrchestrator

class LocalOrchestrator(
        private val provider: CoreProvider
) : BaseOrchestrator() {
}
