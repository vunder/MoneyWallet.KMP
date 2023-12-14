package ru.alexeystarchikov.moneywallet.preferences.domain

sealed interface DataExportState {
    data object None : DataExportState
    data object ExportingAllAccountToCsv : DataExportState
    class ExportingSingleAccountToCsv(val accountName: String) : DataExportState
    data object ExportCompleted : DataExportState

    fun DataExportState.isNotInProgress() =
        this !is ExportingAllAccountToCsv && this !is ExportingSingleAccountToCsv
}
