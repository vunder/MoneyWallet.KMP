package ru.alexeystarchikov.moneywallet.application

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor

@Immutable
class ScanQrCodeViewModel(
    applicationPreferenceAccessor: ApplicationPreferenceAccessor
) : ViewModel() {
    val showQrScanIcon = combine(
        applicationPreferenceAccessor.showQrScanIconFlow,
        applicationPreferenceAccessor.languageFlow.map {
            applicationPreferenceAccessor.isRussian
        }
    ) { show, lang -> show && lang }
}
