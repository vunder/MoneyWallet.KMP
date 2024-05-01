package ru.alexeystarchikov.moneywallet.main_screen.application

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
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val applicationPreferenceAccessor: ApplicationPreferenceAccessor,
    private val preferenceAccessor: PreferenceAccessor,
    private val database: MoneyWalletDatabase
) : ViewModel() {
    val showQrScanIcon = combine(
        transactionPreferenceAccessor.showQrScanIconFlow,
        applicationPreferenceAccessor.languageFlow.map { applicationPreferenceAccessor.isRussian }
    ) { show, lang -> show && lang }
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            transactionPreferenceAccessor.showQrScanIcon && applicationPreferenceAccessor.isRussian
        )

    fun isNotProVersion() = !preferenceAccessor.isProVersion
    fun hasNoAccounts() = !database.accountDao.hasItems()

    fun fulfillProVersion(purchased: Boolean) = preferenceAccessor.fulfillProVersion(purchased)
}
