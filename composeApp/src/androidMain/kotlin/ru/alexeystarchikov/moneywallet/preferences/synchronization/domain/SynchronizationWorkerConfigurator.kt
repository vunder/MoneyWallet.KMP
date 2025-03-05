package ru.alexeystarchikov.moneywallet.preferences.synchronization.domain

interface SynchronizationWorkerConfigurator {
    fun runPeriodically(hoursPeriod: Double, wifiOnly: Boolean)
    fun cancelPeriodical()
}