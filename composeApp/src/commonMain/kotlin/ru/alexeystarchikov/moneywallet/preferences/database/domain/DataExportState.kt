package ru.alexeystarchikov.moneywallet.preferences.database.domain

import kotlinx.coroutines.Job
import kotlinx.io.files.Path

sealed interface DataExportState {
    data object None : DataExportState

    open class Exporting(private val job: Job, val exportType: ExportType) : DataExportState {
        fun cancel() = job.cancel()
    }

    class ExportingAllAccounts(job: Job, exportType: ExportType) : Exporting(job, exportType)

    class ExportingSingleAccount(job: Job, exportType: ExportType, val accountName: String) :
        Exporting(job, exportType)

    class ExportCompleted(val file: Path, val exportType: ExportType) : DataExportState

    class ExportError(val message: String, val exportType: ExportType) : DataExportState

    fun DataExportState.isNotInProgress() =
        this !is ExportingAllAccounts && this !is ExportingSingleAccount
}
