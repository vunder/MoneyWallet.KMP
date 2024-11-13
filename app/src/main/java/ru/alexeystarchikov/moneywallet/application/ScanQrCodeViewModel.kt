package ru.alexeystarchikov.moneywallet.application

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor

@Stable
class ScanQrCodeViewModel(
    private val applicationPreferenceAccessor: ApplicationPreferenceAccessor,
    private val preferenceAccessor: PreferenceAccessor,
    private val database: MoneyWalletDatabase,
) : ViewModel() {
    val showQrScanIcon = combine(
        applicationPreferenceAccessor.showQrScanIconFlow,
        applicationPreferenceAccessor.languageFlow.map { applicationPreferenceAccessor.isRussian }
    ) { show, lang -> show && lang }
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            applicationPreferenceAccessor.showQrScanIcon && applicationPreferenceAccessor.isRussian
        )

    fun hasNoAccounts() = !database.accountDao.hasItems()

    val isRussian get() = preferenceAccessor.isRussian
}