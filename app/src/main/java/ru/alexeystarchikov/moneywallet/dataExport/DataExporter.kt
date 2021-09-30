package ru.alexeystarchikov.moneywallet.dataExport

import kotlinx.coroutines.Job
import java.io.OutputStream
import java.util.*

interface DataExporter {
    fun exportAllAccounts(startDate: Date, endDate: Date, outputStream: OutputStream, job: Job)
    fun exportSingleAccount(startDate: Date, endDate: Date, accountId: UUID, outputStream: OutputStream, job: Job)
}
