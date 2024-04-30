package ru.alexeystarchikov.moneywallet.main_screen.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val preferenceAccessor: ApplicationPreferenceAccessor
):ViewModel() {
    val showQrScanIcon = combine(
        transactionPreferenceAccessor.showQrScanIconFlow,
        preferenceAccessor.languageFlow.map { preferenceAccessor.isRussian }
    ) { show, lang -> show && lang }
        .stateIn(viewModelScope, SharingStarted.Lazily, transactionPreferenceAccessor.showQrScanIcon && preferenceAccessor.isRussian)
}
