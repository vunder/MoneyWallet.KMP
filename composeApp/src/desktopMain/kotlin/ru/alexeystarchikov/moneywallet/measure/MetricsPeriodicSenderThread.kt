package ru.alexeystarchikov.moneywallet.measure

import kotlinx.coroutines.runBlocking

internal class MetricsPeriodicSenderThread : Thread() {
    override fun run() {
        while (isAlive && !isInterrupted) {
            try {
                sleep(30_000)
            } catch (_: Throwable) {
            }
            if (isAlive && !isInterrupted) {
                runBlocking {
                    MeasureSdk.sendMetrics()
                }
            }
        }
    }
}
