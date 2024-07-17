package ru.alexeystarchikov.moneywallet.main_screen.application

import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRate
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage
import java.util.Date

class AppRateImpl(private val storage: AppRateStorage) : AppRate {
    override fun monitor() {
        if (storage.isFirstLaunch()) {
            storage.setInstallDate()
        }
        storage.setLaunchTimes(storage.getLaunchTimes() + 1)
    }

    override fun shouldShowRateDialog(): Boolean =
        storage.getIsAgreeShowDialog() &&
                isOverLaunchTimes &&
                isOverInstallDate &&
                isOverRemindDate

    private val isOverLaunchTimes: Boolean
        get() = storage.getLaunchTimes() >= LAUNCH_TIMES
    private val isOverInstallDate: Boolean
        get() = isOverDate(storage.getInstallDate(), INSTALL_DATE)
    private val isOverRemindDate: Boolean
        get() = isOverDate(storage.getRemindInterval(), REMIND_INTERVAL)

    private fun isOverDate(targetDate: Long, threshold: Int): Boolean {
        return Date().time - targetDate >= threshold * 24 * 60 * 60 * 1000
    }

    companion object {
        private const val INSTALL_DATE = 3
        private const val LAUNCH_TIMES = 10
        private const val REMIND_INTERVAL = 2
    }
}