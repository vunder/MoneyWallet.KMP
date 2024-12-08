package ru.alexeystarchikov.moneywallet.preferences.transactions.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields

class TransactionsPreferencesViewModel(
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor
) : ViewModel() {
    val preserveDecimals = preferenceAccessor.preserveDecimalsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun setPreserveDecimals(value: Boolean) = runBlocking {
        preferenceAccessor.setPreserveDecimals(value)
    }

    val showTime = preferenceAccessor.showTimeFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun setShowTime(value: Boolean) = runBlocking {
        preferenceAccessor.setShowTime(value)
    }

    val dateFormat = preferenceAccessor.dateFormatFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, "dd.MM")

    fun setDateFormat(value: String) = runBlocking {
        preferenceAccessor.setDateFormat(value)
    }

    val transactionAutoFill = preferenceAccessor.transactionAutoFillFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setTransactionAutoFill(value: Boolean) = runBlocking {
        preferenceAccessor.setTransactionAutoFill(value)
    }

    val autoFillingFields = preferenceAccessor.autoFillingFieldsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun setAutoFillingFields(value: String?) = runBlocking {
        preferenceAccessor.setAutoFillingFields(value)
    }

    val autoCorrectAmount = preferenceAccessor.autoCorrectAmountFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setAutoCorrectAmount(value: Boolean) = runBlocking {
        preferenceAccessor.setAutoCorrectAmount(value)
    }

    val useLocationByDefault = preferenceAccessor.useLocationByDefaultFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setUseLocationByDefault(value: Boolean) = runBlocking {
        preferenceAccessor.setUseLocationByDefault(value)
    }

    val activateReceiverSearch = preferenceAccessor.activateReceiverSearchFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setActivateReceiverSearch(value: Boolean) = runBlocking {
        preferenceAccessor.setActivateReceiverSearch(value)
    }

    val activateCategorySearch = preferenceAccessor.activateCategorySearchFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setActivateCategorySearch(value: Boolean) = runBlocking {
        preferenceAccessor.setActivateCategorySearch(value)
    }

    val activateProjectSearch = preferenceAccessor.activateProjectSearchFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setActivateProjectSearch(value: Boolean) = runBlocking {
        preferenceAccessor.setActivateProjectSearch(value)
    }

    val useContacts = preferenceAccessor.useContactsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setUseContacts(value: Boolean) = runBlocking {
        preferenceAccessor.setUseContacts(value)
    }

    val generateTransactionNumber = preferenceAccessor.generateTransactionNumberFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun setGenerateTransactionNumber(value: Boolean) = runBlocking {
        preferenceAccessor.setGenerateTransactionNumber(value)
    }

    val isRussian
        get() = preferenceAccessor.isRussian

    val showQrScanIcon = appPreferenceAccessor.showQrScanIconFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setShowQrScanIcon(value: Boolean) = runBlocking {
        appPreferenceAccessor.setShowQrScanIcon(value)
    }

    val fillSplitsFromReceipt = preferenceAccessor.fillSplitsFromReceiptFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun setFillSplitsFromReceipt(value: Boolean) = runBlocking {
        preferenceAccessor.setFillSplitsFromReceipt(value)
    }

    val fnsSignedIn = combine(
        preferenceAccessor.fnsLoginFlow,
        preferenceAccessor.fnsPasswordFlow
    ) { login, password -> hasCredentials(login, password) }
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    val fnsLogin = preferenceAccessor.fnsLoginFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, "")

    fun setFnsLogin(value: String?) = runBlocking {
        preferenceAccessor.setFnsLogin(value)
    }

    val fnsPassword = preferenceAccessor.fnsPasswordFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, "")

    fun setFnsPassword(value: String?) = runBlocking {
        preferenceAccessor.setFnsPassword(value)
    }

    val transactionTemplateFields = preferenceAccessor.transactionTemplateFieldsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, TransactionTemplateFields.all)

    fun setTransactionTemplateFields(value: TransactionTemplateFields) = runBlocking {
        preferenceAccessor.setTransactionTemplateFields(value)
    }

    val groupTransactions = preferenceAccessor.groupTransactionsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun setGroupTransactions(value: Boolean) = runBlocking {
        preferenceAccessor.setGroupTransactions(value)
    }

    private fun hasCredentials(login: String?, password: String?) =
        !login.isNullOrBlank() && !password.isNullOrBlank()
}
