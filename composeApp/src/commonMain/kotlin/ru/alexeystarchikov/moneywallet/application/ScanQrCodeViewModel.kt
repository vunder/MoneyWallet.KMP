package ru.alexeystarchikov.moneywallet.application

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor

class ScanQrCodeViewModel(
    applicationPreferenceAccessor: ApplicationPreferenceAccessor,
    platform: Platform
) : ViewModel() {
    val showQrScanIcon = combine(
        applicationPreferenceAccessor.showQrScanIconFlow,
        applicationPreferenceAccessor.languageFlow.map {
            platform.isDebug
                    || (platform.country.equals("Russia", ignoreCase = true)
                    && applicationPreferenceAccessor.isRussian)
        }
    ) { show, lang -> show && lang }
}