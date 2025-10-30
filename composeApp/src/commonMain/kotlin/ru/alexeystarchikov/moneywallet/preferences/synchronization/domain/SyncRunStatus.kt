package ru.alexeystarchikov.moneywallet.preferences.synchronization.domain

data class SyncRunStatus(
    val finished: Boolean,
    val progress: Int,
    val progressMessage: String?
)
