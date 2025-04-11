package ru.alexeystarchikov.moneywallet.preferences.confirmations.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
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

    fun setExitConfirmation(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setExitConfirmation(value)
    }

    val scheduledTransactionExecution = preferenceAccessor.scheduledTransactionExecutionFlow
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            true
        )

    fun setScheduledTransactionExecution(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setScheduledTransactionExecution(value)
    }

    val confirmChangesCancellation = preferenceAccessor.confirmChangesCancellationFlow
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            true
        )

    fun setConfirmChangesCancellation(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setConfirmChangesCancellation(value)
    }
}
