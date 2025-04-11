package ru.alexeystarchikov.moneywallet.domain

interface BackgroundWorkerHelper {
    fun runDatabaseMaintenance(suppressNotification: Boolean = false)
    fun runDatabaseMaintenancePeriodically()
    fun cancelDatabaseMaintenancePeriodically()
}