package ru.alexeystarchikov.moneywallet.preferences.database.domain

sealed interface ExportType {
    data object CsvExport : ExportType
    data object ExcelExport : ExportType
}
