package ru.alexeystarchikov.moneywallet.preferences.confirmations.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import ru.alexeystarchikov.moneywallet.domain.ConfirmationsPreferenceAccessor

class ConfirmationsPreferencesViewModel(
    private val preferenceAccessor: ConfirmationsPreferenceAccessor
) : ViewModel() {
    val exitConfirmation = preferenceAccessor.exitConfirmationFlow
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            true
        )

    fun setExitConfirmation(value: Boolean) = runBlocking {
        preferenceAccessor.setExitConfirmation(value)
    }

    val scheduledTransactionExecution = preferenceAccessor.scheduledTransactionExecutionFlow
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            true
        )

    fun setScheduledTransactionExecution(value: Boolean) = runBlocking {
        preferenceAccessor.setScheduledTransactionExecution(value)
    }

    val confirmChangesCancellation = preferenceAccessor.confirmChangesCancellationFlow
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            true
        )

    fun setConfirmChangesCancellation(value: Boolean) = runBlocking {
        preferenceAccessor.setConfirmChangesCancellation(value)
    }
}
