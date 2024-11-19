package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider

interface PreferenceAccessor {
    val isRussian: Boolean

    // Confirmations
    var exitConfirmation: Boolean
    val exitConfirmationFlow: Flow<Boolean>
    var scheduledTransactionExecution: Boolean
    val scheduledTransactionExecutionFlow: Flow<Boolean>
    var confirmChangesCancellation: Boolean
    val confirmChangesCancellationFlow: Flow<Boolean>

    val proVersionStatus: PurchaseStatus
    val proVersionStatusFlow: Flow<PurchaseStatus>
    val isProVersion: Boolean
    val isProVersionFlow: Flow<Boolean>
    fun fulfillProVersion(fulfilled: Boolean)

    var exportDateFormat: String
    var exportDecimalSeparator: String
    var exportGroupSeparator: String
    var exportFieldsOrder: String?

    // Analytics
    var crashReports: Boolean
    val crashReportsFlow: Flow<Boolean>
    var autoSendCrashReports: Boolean
    val autoSendCrashReportsFlow: Flow<Boolean>
    var sendAnalytics: Boolean
    val sendAnalyticsFlow: Flow<Boolean>
}
