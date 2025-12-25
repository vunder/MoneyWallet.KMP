package ru.alexeystarchikov.moneywallet.preferences.synchronization.domain

import androidx.compose.runtime.Stable
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.models.worklog.Status

@Stable
data class SyncStatus(
    val startTime: LocalDateTime,
    val status: Status,
    val totalChanges: Int,
    val summary: String
)
