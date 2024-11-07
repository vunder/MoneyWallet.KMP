package ru.alexeystarchikov.moneywallet.preferences.synchronization.domain

import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.models.worklog.Status

data class SyncStatus(
    val startTime: LocalDateTime,
    val status: Status,
    val totalChanges: Int,
    val summary: String
)
