package ru.alexeystarchikov.moneywallet.dataExport

import kotlinx.coroutines.Job
import kotlinx.datetime.LocalDateTime
import kotlinx.io.RawSink
import kotlin.uuid.Uuid

interface DataExporter {
    suspend fun exportAllAccounts(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        sink: RawSink,
        job: Job
    )

    suspend fun exportSingleAccount(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        accountId: Uuid,
        sink: RawSink,
        job: Job
    )
}
