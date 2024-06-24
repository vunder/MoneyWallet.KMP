package ru.alexeystarchikov.moneywallet.application

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import javax.inject.Inject

@Stable
@HiltViewModel
class ScanQrCodeViewModel @Inject constructor(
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

    fun isNotProVersion() = !preferenceAccessor.isProVersion
    fun hasNoAccounts() = !database.accountDao.hasItems()

    fun fulfillProVersion(purchased: Boolean) = preferenceAccessor.fulfillProVersion(purchased)

    val isProVersion
        get() = preferenceAccessor.isProVersionFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.isProVersion
        )
    val isRussian get() = preferenceAccessor.isRussian

}