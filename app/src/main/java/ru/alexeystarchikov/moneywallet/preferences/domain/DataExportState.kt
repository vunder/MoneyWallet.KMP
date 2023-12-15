package ru.alexeystarchikov.moneywallet.preferences.domain

import kotlinx.coroutines.Job
import java.io.File

sealed interface DataExportState {
    data object None : DataExportState
    class ExportingAllAccountToCsv(private val job: Job) : DataExportState {
        fun cancel() = job.cancel()
    }

    class ExportingSingleAccountToCsv(private val job: Job, val accountName: String) :
        DataExportState {
        fun cancel() = job.cancel()
    }

    class ExportCompleted(val file: File, val exportType: String) : DataExportState

    class ExportError(val message: String) : DataExportState

    fun DataExportState.isNotInProgress() =
        this !is ExportingAllAccountToCsv && this !is ExportingSingleAccountToCsv
}
