package ru.alexeystarchikov.moneywallet.measure

import kotlinx.coroutines.runBlocking

internal class MetricsPeriodicSenderThread : Thread() {
    override fun run() {
        while (isAlive && !isInterrupted) {
            try {
                sleep(METRICS_SENDING_INTERVAL)
            } catch (ex: Throwable) {
                if (ex is InterruptedException)
                    break
            }
            if (isAlive && !isInterrupted) {
                runBlocking {
                    MeasureSdk.sendMetrics()
                }
            }
        }
    }

    companion object {
        const val METRICS_SENDING_INTERVAL = 30_000L;
    }
}
