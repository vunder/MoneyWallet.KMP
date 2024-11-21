package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow

interface AnalyticsPreferenceAccessor : PreferenceBackupRestore {
    suspend fun configureService()

    suspend fun setCrashReports(value: Boolean)
    val crashReportsFlow: Flow<Boolean>
    suspend fun setAutoSendCrashReports(value: Boolean)
    val autoSendCrashReportsFlow: Flow<Boolean>
    suspend fun setSendAnalytics(value: Boolean)
    val sendAnalyticsFlow: Flow<Boolean>
}