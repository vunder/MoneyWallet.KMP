package ru.alexeystarchikov.moneywallet.dataExport

import kotlinx.coroutines.Job
import kotlinx.datetime.LocalDateTime
import java.io.OutputStream
import java.util.UUID

interface DataExporter {
    fun exportAllAccounts(startDate: LocalDateTime, endDate: LocalDateTime, outputStream: OutputStream, job: Job)
    fun exportSingleAccount(startDate: LocalDateTime, endDate: LocalDateTime, accountId: UUID, outputStream: OutputStream, job: Job)
}
