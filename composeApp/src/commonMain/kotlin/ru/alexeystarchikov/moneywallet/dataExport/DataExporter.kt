package ru.alexeystarchikov.moneywallet.dataExport

import kotlinx.coroutines.Job
import kotlinx.datetime.LocalDateTime
import java.io.OutputStream
import kotlin.uuid.Uuid

interface DataExporter {
    suspend fun exportAllAccounts(startDate: LocalDateTime, endDate: LocalDateTime, outputStream: OutputStream, job: Job)
    suspend fun exportSingleAccount(startDate: LocalDateTime, endDate: LocalDateTime, accountId: Uuid, outputStream: OutputStream, job: Job)
}
