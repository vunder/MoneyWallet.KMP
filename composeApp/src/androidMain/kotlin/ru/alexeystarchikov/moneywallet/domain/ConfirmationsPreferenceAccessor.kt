package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow

interface ConfirmationsPreferenceAccessor : PreferenceBackupRestore {
    suspend fun setExitConfirmation(value: Boolean)
    val exitConfirmationFlow: Flow<Boolean>
    suspend fun setScheduledTransactionExecution(value: Boolean)
    val scheduledTransactionExecutionFlow: Flow<Boolean>
    suspend fun setConfirmChangesCancellation(value: Boolean)
    val confirmChangesCancellationFlow: Flow<Boolean>
}