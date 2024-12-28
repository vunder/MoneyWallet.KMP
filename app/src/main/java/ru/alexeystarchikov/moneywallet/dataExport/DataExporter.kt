package ru.alexeystarchikov.moneywallet.dataExport

import kotlinx.coroutines.Job
import kotlinx.datetime.LocalDateTime
import java.io.OutputStream
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
interface DataExporter {
    fun exportAllAccounts(startDate: LocalDateTime, endDate: LocalDateTime, outputStream: OutputStream, job: Job)
    fun exportSingleAccount(startDate: LocalDateTime, endDate: LocalDateTime, accountId: Uuid, outputStream: OutputStream, job: Job)
}
