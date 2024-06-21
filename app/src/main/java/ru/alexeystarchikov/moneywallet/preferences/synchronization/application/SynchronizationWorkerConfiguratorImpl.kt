package ru.alexeystarchikov.moneywallet.preferences.synchronization.application

import android.content.Context
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SynchronizationWorkerConfigurator
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker

class SynchronizationWorkerConfiguratorImpl(
    private val context: Context
) : SynchronizationWorkerConfigurator {
    override fun runPeriodically(hoursPeriod: Double, wifiOnly: Boolean) =
        SynchronizationWorker.launchPeriodically(
            context,
            hoursPeriod,
            wifiOnly
        )

    override fun cancelPeriodical() {
        SynchronizationWorker.cancelPeriodically(context)
    }
}