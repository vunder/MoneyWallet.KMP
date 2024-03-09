package ru.alexeystarchikov.moneywallet.preferences.confirmations.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import javax.inject.Inject

@HiltViewModel
class ConfirmationsPreferencesViewModel @Inject constructor(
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
