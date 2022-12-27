package ru.alexeystarchikov.moneywallet.services.notifications.models

/**
 * Notification about changes after sync to refresh UI
 */
data class SyncNotification(
    val tableName: String
)
