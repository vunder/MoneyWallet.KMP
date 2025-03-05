package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow

interface AnalyticsPreferenceAccessor : PreferenceBackupRestore {
    suspend fun setEverAskedForTracking(value: Boolean)
    val everAskedForTracking: Flow<Boolean>
    suspend fun setCrashReports(value: Boolean)
    val crashReportsFlow: Flow<Boolean>
    suspend fun setSendAnalytics(value: Boolean)
    val sendAnalyticsFlow: Flow<Boolean>
}