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
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import javax.inject.Inject
import javax.inject.Named

@HiltViewModel
class MainViewModel @Inject constructor(
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val applicationPreferenceAccessor: ApplicationPreferenceAccessor,
    private val preferenceAccessor: PreferenceAccessor,
    private val database: MoneyWalletDatabase,
    @Named("GenericSync")
    private val authWrapper: AuthLayerWrapper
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

    val syncEnabled = preferenceAccessor.syncEnabledFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.syncEnabled)
    val authState get() = authWrapper.state
    val authUserId get() = authWrapper.userId
    val authHeader get() = authWrapper.authHeader

    val proVersionStatus
        get() = preferenceAccessor.proVersionStatusFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.proVersionStatus
        )
    val isProVersion
        get() = preferenceAccessor.isProVersionFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.isProVersion
        )
    val isRussian get() = preferenceAccessor.isRussian
}
