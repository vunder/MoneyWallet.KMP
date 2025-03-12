package ru.alexeystarchikov.moneywallet.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor

class ScanQrCodeViewModel(
    private val applicationPreferenceAccessor: ApplicationPreferenceAccessor
) : ViewModel() {
    val showQrScanIcon = combine(
        applicationPreferenceAccessor.showQrScanIconFlow,
        applicationPreferenceAccessor.languageFlow.map { applicationPreferenceAccessor.isRussian }
    ) { show, lang -> show && lang }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(1000),
            applicationPreferenceAccessor.isRussian
        )

    val isRussian get() = applicationPreferenceAccessor.isRussian
}