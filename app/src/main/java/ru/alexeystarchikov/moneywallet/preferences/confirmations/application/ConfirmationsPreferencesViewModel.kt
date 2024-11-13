package ru.alexeystarchikov.moneywallet.preferences.confirmations.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor

class ConfirmationsPreferencesViewModel(
    private val preferenceAccessor: PreferenceAccessor
) : ViewModel() {
    val exitConfirmation
        get() = preferenceAccessor.exitConfirmationFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.exitConfirmation
            )

    fun setExitConfirmation(value: Boolean) {
        preferenceAccessor.exitConfirmation = value
    }

    val scheduledTransactionExecution
        get() = preferenceAccessor.scheduledTransactionExecutionFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.scheduledTransactionExecution
            )

    fun setScheduledTransactionExecution(value: Boolean) {
        preferenceAccessor.scheduledTransactionExecution = value
    }

    val confirmChangesCancellation
        get() = preferenceAccessor.confirmChangesCancellationFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.confirmChangesCancellation
            )

    fun setConfirmChangesCancellation(value: Boolean) {
        preferenceAccessor.confirmChangesCancellation = value
    }
}
