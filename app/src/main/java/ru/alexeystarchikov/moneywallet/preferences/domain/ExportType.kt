package ru.alexeystarchikov.moneywallet.preferences.domain

sealed interface ExportType {
    data object CsvExport : ExportType
    data object ExcelExport : ExportType
}
