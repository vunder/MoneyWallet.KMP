package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow

interface DataExportPreferenceAccessor : PreferenceBackupRestore {
    suspend fun setExportDateFormat(value: String)
    val exportDateFormatFlow: Flow<String>
    suspend fun setExportDecimalSeparator(value: String)
    val exportDecimalSeparatorFlow: Flow<String>
    suspend fun setExportGroupSeparator(value: String)
    val exportGroupSeparatorFlow: Flow<String>
    suspend fun setExportFieldsOrder(value: String?)
    val exportFieldsOrderFlow: Flow<String?>
}