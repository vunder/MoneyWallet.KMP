package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper

class IOSBackgroundWorkerHelper : BackgroundWorkerHelper {
    override fun runDatabaseMaintenance(suppressNotification: Boolean) {
//        TODO("Not yet implemented")
    }

    override fun runDatabaseMaintenancePeriodically() {
//        TODO("Not yet implemented")
    }

    override fun cancelDatabaseMaintenancePeriodically() {
//        TODO("Not yet implemented")
    }
}