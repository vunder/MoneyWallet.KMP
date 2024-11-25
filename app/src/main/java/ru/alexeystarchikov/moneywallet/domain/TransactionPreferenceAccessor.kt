package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow

interface TransactionPreferenceAccessor:PreferenceBackupRestore {
    val isRussian: Boolean

    suspend fun setPreserveDecimals(value:  Boolean)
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
    var activateReceiverSearch: Boolean
    val activateReceiverSearchFlow: Flow<Boolean>
    var activateCategorySearch: Boolean
    val activateCategorySearchFlow: Flow<Boolean>
    var activateProjectSearch: Boolean
    val activateProjectSearchFlow: Flow<Boolean>
    var useContacts: Boolean
    val useContactsFlow: Flow<Boolean>
    var generateTransactionNumber: Boolean
    val generateTransactionNumberFlow: Flow<Boolean>
    var groupTransactions: Boolean
    val groupTransactionsFlow: Flow<Boolean>
    var transactionTemplateFields: TransactionTemplateFields
    val transactionTemplateFieldsFlow: Flow<TransactionTemplateFields>
    var fieldsOrder: List<String>
    val fieldsOrderFlow: Flow<List<String>>

    // QR
    var fillSplitsFromReceipt: Boolean
    val fillSplitsFromReceiptFlow: Flow<Boolean>
    var fnsLogin: String?
    val fnsLoginFlow: Flow<String?>
    var fnsPassword: String?
    val fnsPasswordFlow: Flow<String?>
}
