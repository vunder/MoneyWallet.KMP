package ru.alexeystarchikov.moneywallet.dataExport

import kotlinx.coroutines.Job
import kotlinx.datetime.LocalDateTime
import kotlinx.io.Sink
import kotlin.uuid.Uuid

interface DataExporter {
    suspend fun exportAllAccounts(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        sink: Sink,
        job: Job
    )

    suspend fun exportSingleAccount(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        accountId: Uuid,
        sink: Sink,
        job: Job
    )
}
