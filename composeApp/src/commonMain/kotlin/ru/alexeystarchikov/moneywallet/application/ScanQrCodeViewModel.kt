package ru.alexeystarchikov.moneywallet.application

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor

class ScanQrCodeViewModel(
    private val applicationPreferenceAccessor: ApplicationPreferenceAccessor
) : ViewModel() {
    val showQrScanIcon = combine(
        applicationPreferenceAccessor.showQrScanIconFlow,
        applicationPreferenceAccessor.languageFlow.map { applicationPreferenceAccessor.isRussian }
    ) { show, lang -> show && lang }

    val isRussian get() = applicationPreferenceAccessor.isRussian
}