package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow

interface TransactionPreferenceAccessor : PreferenceBackupRestore {
    val isRussian: Boolean

    suspend fun setPreserveDecimals(value: Boolean)
    val preserveDecimalsFlow: Flow<Boolean>

    suspend fun setShowTime(value: Boolean)
    val showTimeFlow: Flow<Boolean>
    suspend fun setDateFormat(value: String)
    val dateFormatFlow: Flow<String>
    val timeFormat: String
    suspend fun setTransactionAutoFill(value: Boolean)
    val transactionAutoFillFlow: Flow<Boolean>
    suspend fun setAutoFillingFields(value: String?)
    val autoFillingFieldsFlow: Flow<String?>
    suspend fun setAutoCorrectAmount(value: Boolean)
    val autoCorrectAmountFlow: Flow<Boolean>
    suspend fun setUseLocationByDefault(value: Boolean)
    val useLocationByDefaultFlow: Flow<Boolean>
    suspend fun setActivateReceiverSearch(value: Boolean)
    val activateReceiverSearchFlow: Flow<Boolean>
    suspend fun setActivateCategorySearch(value: Boolean)
    val activateCategorySearchFlow: Flow<Boolean>
    suspend fun setActivateProjectSearch(value: Boolean)
    val activateProjectSearchFlow: Flow<Boolean>
    suspend fun setUseContacts(value: Boolean)
    val useContactsFlow: Flow<Boolean>
    suspend fun setGenerateTransactionNumber(value: Boolean)
    val generateTransactionNumberFlow: Flow<Boolean>
    suspend fun setGroupTransactions(value: Boolean)
    val groupTransactionsFlow: Flow<Boolean>
    suspend fun setTransactionTemplateFields(value: TransactionTemplateFields)
    val transactionTemplateFieldsFlow: Flow<TransactionTemplateFields>
    suspend fun setFieldsOrder(value: List<String>)
    val fieldsOrderFlow: Flow<List<String>>

    // QR
    suspend fun setFillSplitsFromReceipt(value: Boolean)
    val fillSplitsFromReceiptFlow: Flow<Boolean>
    suspend fun setFnsLogin(value: String?)
    val fnsLoginFlow: Flow<String?>
    suspend fun setFnsPassword(value: String?)
    val fnsPasswordFlow: Flow<String?>
}
