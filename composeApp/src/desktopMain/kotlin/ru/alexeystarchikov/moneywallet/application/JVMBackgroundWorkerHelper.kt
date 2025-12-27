package ru.alexeystarchikov.moneywallet.application

import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent

class JVMBackgroundWorkerHelper : BackgroundWorkerHelper {
    override fun runDatabaseMaintenance(suppressNotification: Boolean) {
        GlobalBus.post(ShowSnackbarMessageEvent("Database maintenance is not available yet on desktop"))
    }

    override fun runDatabaseMaintenancePeriodically() {
//        GlobalBus.post(ShowSnackbarMessageEvent("Periodical database maintenance is not available yet on desktop"))
    }

    override fun cancelDatabaseMaintenancePeriodically() {
    }
}
