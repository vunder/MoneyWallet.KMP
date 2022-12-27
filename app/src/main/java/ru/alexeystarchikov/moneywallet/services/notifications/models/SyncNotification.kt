package ru.alexeystarchikov.moneywallet.services.notifications.models

import ru.alexeystarchikov.moneywallet.eventbus.BusEvent

/**
 * Notification about changes after sync to refresh UI
 */
data class SyncNotification(
    val tableName: String
) : BusEvent
