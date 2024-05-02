package ru.alexeystarchikov.moneywallet.preferences.transactions.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import javax.inject.Inject

@HiltViewModel
class TransactionsPreferencesViewModel @Inject constructor(
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor
) : ViewModel() {
    val preserveDecimals
        get() = preferenceAccessor.preserveDecimalsFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.preserveDecimals
            )

    fun setPreserveDecimals(value: Boolean) {
        preferenceAccessor.preserveDecimals = value
    }

    val showTime
        get() = preferenceAccessor.showTimeFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.showTime
            )

    fun setShowTime(value: Boolean) {
        preferenceAccessor.showTime = value
    }

    val dateFormat
        get() = preferenceAccessor.dateFormatFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.dateFormat
            )

    fun setDateFormat(value: String) {
        preferenceAccessor.dateFormat = value
    }

    val transactionAutoFill
        get() = preferenceAccessor.transactionAutoFillFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.transactionAutoFill
            )

    fun setTransactionAutoFill(value: Boolean) {
        preferenceAccessor.transactionAutoFill = value
    }

    val autoFillingFields
        get() = preferenceAccessor.autoFillingFieldsFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.autoFillingFields
            )

    fun setAutoFillingFields(value: String?) {
        preferenceAccessor.autoFillingFields = value
    }

    val autoCorrectAmount
        get() = preferenceAccessor.autoCorrectAmountFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.autoCorrectAmount
            )

    fun setAutoCorrectAmount(value: Boolean) {
        preferenceAccessor.autoCorrectAmount = value
    }

    val useLocationByDefault
        get() = preferenceAccessor.useLocationByDefaultFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.useLocationByDefault
            )

    fun setUseLocationByDefault(value: Boolean) {
        preferenceAccessor.useLocationByDefault = value
    }

    val activateReceiverSearch
        get() = preferenceAccessor.activateReceiverSearchFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.activateReceiverSearch
            )

    fun setActivateReceiverSearch(value: Boolean) {
        preferenceAccessor.activateReceiverSearch = value
    }

    val activateCategorySearch
        get() = preferenceAccessor.activateCategorySearchFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.activateCategorySearch
            )

    fun setActivateCategorySearch(value: Boolean) {
        preferenceAccessor.activateCategorySearch = value
    }

    val activateProjectSearch
        get() = preferenceAccessor.activateProjectSearchFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.activateProjectSearch
            )

    fun setActivateProjectSearch(value: Boolean) {
        preferenceAccessor.activateProjectSearch = value
    }

    val useContacts
        get() = preferenceAccessor.useContactsFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.useContacts
            )

    fun setUseContacts(value: Boolean) {
        preferenceAccessor.useContacts = value
    }

    val generateTransactionNumber
        get() = preferenceAccessor.generateTransactionNumberFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.generateTransactionNumber
            )

    fun setGenerateTransactionNumber(value: Boolean) {
        preferenceAccessor.generateTransactionNumber = value
    }

    val isRussian
        get() = preferenceAccessor.isRussian

    val showQrScanIcon
        get() = appPreferenceAccessor.showQrScanIconFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                appPreferenceAccessor.showQrScanIcon
            )

    fun setShowQrScanIcon(value: Boolean) {
        appPreferenceAccessor.showQrScanIcon = value
    }

    val fillSplitsFromReceipt
        get() = preferenceAccessor.fillSplitsFromReceiptFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.fillSplitsFromReceipt
            )

    fun setFillSplitsFromReceipt(value: Boolean) {
        preferenceAccessor.fillSplitsFromReceipt = value
    }

    val fnsSignedIn
        get() = combine(
            preferenceAccessor.fnsLoginFlow,
            preferenceAccessor.fnsPasswordFlow
        ) { login, password -> hasCredentials(login, password) }
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                hasCredentials(preferenceAccessor.fnsLogin, preferenceAccessor.fnsPassword)
            )

    val fnsLogin
        get() = preferenceAccessor.fnsLoginFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.fnsLogin
            )

    fun setFnsLogin(value: String?) {
        preferenceAccessor.fnsLogin = value
    }

    val fnsPassword
        get() = preferenceAccessor.fnsPasswordFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.fnsPassword
            )

    fun setFnsPassword(value: String?) {
        preferenceAccessor.fnsPassword = value
    }

    val transactionTemplateFields
        get() = preferenceAccessor.transactionTemplateFieldsFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.transactionTemplateFields
            )

    fun setTransactionTemplateFields(value: TransactionTemplateFields) {
        preferenceAccessor.transactionTemplateFields = value
    }

    val groupTransactions
        get() = preferenceAccessor.groupTransactionsFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.groupTransactions
            )

    fun setGroupTransactions(value: Boolean) {
        preferenceAccessor.groupTransactions = value
    }

    private fun hasCredentials(login: String?, password: String?) =
        !login.isNullOrBlank() && !password.isNullOrBlank()
}
