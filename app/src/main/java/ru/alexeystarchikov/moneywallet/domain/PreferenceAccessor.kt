package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow

interface PreferenceAccessor {
    val isRussian: Boolean

    // Confirmations
    var exitConfirmation: Boolean
    val exitConfirmationFlow: Flow<Boolean>
    var scheduledTransactionExecution: Boolean
    val scheduledTransactionExecutionFlow: Flow<Boolean>
    var confirmChangesCancellation: Boolean
    val confirmChangesCancellationFlow: Flow<Boolean>

    var exportDateFormat: String
    var exportDecimalSeparator: String
    var exportGroupSeparator: String
    var exportFieldsOrder: String?
}
