package ru.alexeystarchikov.moneywallet.main_screen.domain

import kotlinx.coroutines.flow.Flow
import java.util.Date

interface AppRateStorage {
    suspend fun isFirstLaunch(): Boolean
    suspend fun getInstallDate(): Long
    suspend fun setInstallDate()
    suspend fun getLaunchTimes(): Int
    suspend fun increaseLaunchTimes()
    suspend fun getIsAgreeShowDialog(): Boolean
    suspend fun setAgreeShowDialog(value: Boolean)
    suspend fun getRemindInterval(): Long
    suspend fun setRemindInterval()

    val changesFlow: Flow<Unit>
}