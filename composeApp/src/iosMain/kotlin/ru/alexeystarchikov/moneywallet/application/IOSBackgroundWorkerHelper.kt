package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper

class IOSBackgroundWorkerHelper : BackgroundWorkerHelper {
    override fun runDatabaseMaintenance(suppressNotification: Boolean) {
//        TODO("Not yet implemented")
    }

    override fun runDatabaseMaintenancePeriodically() {
        scheduleDatabaseMaintenanceFunction()
    }

    override fun cancelDatabaseMaintenancePeriodically() {
        cancelDatabaseMaintenanceFunction()
    }
}

lateinit var scheduleDatabaseMaintenanceFunction: () -> Unit
lateinit var cancelDatabaseMaintenanceFunction: () -> Unit
