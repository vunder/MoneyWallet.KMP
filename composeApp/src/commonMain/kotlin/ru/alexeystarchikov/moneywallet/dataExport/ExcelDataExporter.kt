package ru.alexeystarchikov.moneywallet.dataExport

import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase

expect fun buildExcelDataExporter(
    fieldsOrder: Map<ExportField, Boolean>,
    database: IMoneyWalletDatabase
): DataExporter
