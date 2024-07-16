package ru.alexeystarchikov.moneywallet.main_screen.domain

import kotlinx.coroutines.flow.Flow
import java.util.Date

interface AppRateStorage {
    fun isFirstLaunch(): Boolean
    fun getInstallDate(): Long
    fun setInstallDate()
    fun getLaunchTimes(): Int
    fun setLaunchTimes(value: Int)
    fun getIsAgreeShowDialog(): Boolean
    fun setAgreeShowDialog(value: Boolean)
    fun getRemindInterval(): Long
    fun setRemindInterval()

    val changesFlow: Flow<Unit>
}