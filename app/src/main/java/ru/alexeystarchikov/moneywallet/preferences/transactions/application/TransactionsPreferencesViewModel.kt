package ru.alexeystarchikov.moneywallet.preferences.transactions.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields

class TransactionsPreferencesViewModel(
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor
) : ViewModel() {
    val preserveDecimals = preferenceAccessor.preserveDecimalsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.preserveDecimals)

    fun setPreserveDecimals(value: Boolean) = viewModelScope.launch {
        preferenceAccessor.preserveDecimals = value
    }

    val showTime = preferenceAccessor.showTimeFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.showTime)

    fun setShowTime(value: Boolean) = viewModelScope.launch {
        preferenceAccessor.showTime = value
    }

    val dateFormat = preferenceAccessor.dateFormatFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.dateFormat)

    fun setDateFormat(value: String) = viewModelScope.launch {
        preferenceAccessor.dateFormat = value
    }

    val transactionAutoFill = preferenceAccessor.transactionAutoFillFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.transactionAutoFill)

    fun setTransactionAutoFill(value: Boolean) = viewModelScope.launch {
        preferenceAccessor.transactionAutoFill = value
    }

    val autoFillingFields = preferenceAccessor.autoFillingFieldsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.autoFillingFields)

    fun setAutoFillingFields(value: String?) = viewModelScope.launch {
        preferenceAccessor.autoFillingFields = value
    }

    val autoCorrectAmount = preferenceAccessor.autoCorrectAmountFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.autoCorrectAmount)

    fun setAutoCorrectAmount(value: Boolean) = viewModelScope.launch {
        preferenceAccessor.autoCorrectAmount = value
    }

    val useLocationByDefault = preferenceAccessor.useLocationByDefaultFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.useLocationByDefault)

    fun setUseLocationByDefault(value: Boolean) = viewModelScope.launch {
        preferenceAccessor.useLocationByDefault = value
    }

    val activateReceiverSearch = preferenceAccessor.activateReceiverSearchFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.activateReceiverSearch)

    fun setActivateReceiverSearch(value: Boolean) = viewModelScope.launch {
        preferenceAccessor.activateReceiverSearch = value
    }

    val activateCategorySearch = preferenceAccessor.activateCategorySearchFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.activateCategorySearch)

    fun setActivateCategorySearch(value: Boolean) = viewModelScope.launch {
        preferenceAccessor.activateCategorySearch = value
    }

    val activateProjectSearch = preferenceAccessor.activateProjectSearchFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.activateProjectSearch)

    fun setActivateProjectSearch(value: Boolean) {
        preferenceAccessor.activateProjectSearch = value
    }

    val useContacts = preferenceAccessor.useContactsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.useContacts)

    fun setUseContacts(value: Boolean) = viewModelScope.launch {
        preferenceAccessor.useContacts = value
    }

    val generateTransactionNumber = preferenceAccessor.generateTransactionNumberFlow
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.generateTransactionNumber
        )

    fun setGenerateTransactionNumber(value: Boolean) = viewModelScope.launch {
        preferenceAccessor.generateTransactionNumber = value
    }

    val isRussian
        get() = preferenceAccessor.isRussian

    val showQrScanIcon = appPreferenceAccessor.showQrScanIconFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setShowQrScanIcon(value: Boolean) = viewModelScope.launch {
        appPreferenceAccessor.setShowQrScanIcon(value)
    }

    val fillSplitsFromReceipt = preferenceAccessor.fillSplitsFromReceiptFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.fillSplitsFromReceipt)

    fun setFillSplitsFromReceipt(value: Boolean) = viewModelScope.launch {
        preferenceAccessor.fillSplitsFromReceipt = value
    }

    val fnsSignedIn = combine(
        preferenceAccessor.fnsLoginFlow,
        preferenceAccessor.fnsPasswordFlow
    ) { login, password -> hasCredentials(login, password) }
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            hasCredentials(preferenceAccessor.fnsLogin, preferenceAccessor.fnsPassword)
        )

    val fnsLogin = preferenceAccessor.fnsLoginFlow
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.fnsLogin
        )

    fun setFnsLogin(value: String?) = viewModelScope.launch {
        preferenceAccessor.fnsLogin = value
    }

    val fnsPassword = preferenceAccessor.fnsPasswordFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.fnsPassword)

    fun setFnsPassword(value: String?) = viewModelScope.launch {
        preferenceAccessor.fnsPassword = value
    }

    val transactionTemplateFields = preferenceAccessor.transactionTemplateFieldsFlow
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.transactionTemplateFields
        )

    fun setTransactionTemplateFields(value: TransactionTemplateFields) = viewModelScope.launch {
        preferenceAccessor.transactionTemplateFields = value
    }

    val groupTransactions = preferenceAccessor.groupTransactionsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.groupTransactions)

    fun setGroupTransactions(value: Boolean) = viewModelScope.launch {
        preferenceAccessor.groupTransactions = value
    }

    private fun hasCredentials(login: String?, password: String?) =
        !login.isNullOrBlank() && !password.isNullOrBlank()
}
