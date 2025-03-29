package ru.alexeystarchikov.moneywallet.main_screen.application

import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRate
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage
import ru.alexeystarchikov.moneywallet.services.TimeService

class AppRateImpl(
    private val storage: AppRateStorage,
    private val timeService: TimeService
) : AppRate {
    override suspend fun monitor() {
        if (storage.isFirstLaunch()) {
            storage.setInstallDate()
        }
        storage.increaseLaunchTimes()
    }

    override suspend fun shouldShowRateDialog(): Boolean =
        storage.getIsAgreeShowDialog() &&
                isOverLaunchTimes() &&
                isOverInstallDate() &&
                isOverRemindDate()

    private suspend fun isOverLaunchTimes(): Boolean =
        storage.getLaunchTimes() >= LAUNCH_TIMES

    private suspend fun isOverInstallDate(): Boolean =
        isOverDate(storage.getInstallDate(), INSTALL_DATE)

    private suspend fun isOverRemindDate(): Boolean =
        isOverDate(storage.getRemindInterval(), REMIND_INTERVAL)

    private fun isOverDate(targetDate: Long, threshold: Int): Boolean {
        return timeService.getTime() - targetDate >= threshold * 24 * 60 * 60 * 1000
    }

    companion object {
        private const val INSTALL_DATE = 3
        private const val LAUNCH_TIMES = 10
        private const val REMIND_INTERVAL = 2
    }
}