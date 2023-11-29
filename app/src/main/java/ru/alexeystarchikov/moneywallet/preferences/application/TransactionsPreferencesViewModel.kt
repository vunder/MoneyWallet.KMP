package ru.alexeystarchikov.moneywallet.preferences.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import javax.inject.Inject

@HiltViewModel
class TransactionsPreferencesViewModel @Inject constructor(
    private val preferenceAccessor: PreferenceAccessor
) : ViewModel() {
    val preserveDecimals
        get() = preferenceAccessor.preserveDecimalsFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.preserveDecimals
            )

    fun setPreserveDecimals(value: Boolean) {
        preferenceAccessor.preserveDecimals = value
    }

    val showTime
        get() = preferenceAccessor.showTimeFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.showTime
            )

    fun setShowTime(value: Boolean) {
        preferenceAccessor.showTime = value
    }

    val dateFormat
        get() = preferenceAccessor.dateFormatFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.dateFormat
            )

    fun setDateFormat(value: String) {
        preferenceAccessor.dateFormat = value
    }

    val transactionAutoFill
        get() = preferenceAccessor.transactionAutoFillFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.transactionAutoFill
            )

    fun setTransactionAutoFill(value: Boolean) {
        preferenceAccessor.transactionAutoFill = value
    }

    val autoFillingFields
        get() = preferenceAccessor.autoFillingFieldsFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.autoFillingFields
            )

    fun setAutoFillingFields(value: String?) {
        preferenceAccessor.autoFillingFields = value
    }
}
