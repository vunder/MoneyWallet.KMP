package ru.alexeystarchikov.moneywallet.measure

import kotlinx.coroutines.runBlocking

internal class MetricsPeriodicSender : Thread() {
    override fun run() {
        while (isAlive && !isInterrupted) {
            sleep(30_000)
            runBlocking {
                MeasureSdk.sendMetrics()
            }
        }
    }
}
