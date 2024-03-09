package ru.alexeystarchikov.moneywallet.preferences.synchronization.domain

import ru.alexeystarchikov.moneywallet.models.worklog.Status
import java.util.Date

data class SyncStatus(
    val startTime: Date,
    val status: Status,
    val totalChanges: Int,
    val summary: String
)
