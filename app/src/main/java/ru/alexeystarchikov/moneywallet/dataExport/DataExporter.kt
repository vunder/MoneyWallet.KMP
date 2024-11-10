package ru.alexeystarchikov.moneywallet.dataExport

import com.benasher44.uuid.Uuid
import kotlinx.coroutines.Job
import kotlinx.datetime.LocalDateTime
import java.io.OutputStream

interface DataExporter {
    fun exportAllAccounts(startDate: LocalDateTime, endDate: LocalDateTime, outputStream: OutputStream, job: Job)
    fun exportSingleAccount(startDate: LocalDateTime, endDate: LocalDateTime, accountId: Uuid, outputStream: OutputStream, job: Job)
}
