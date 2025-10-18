package ru.alexeystarchikov.moneywallet.dataExport

import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase

actual fun buildExcelDataExporter(
    fieldsOrder: Map<ExportField, Boolean>,
    database: IMoneyWalletDatabase
): DataExporter {
    TODO("Not yet implemented")
}
