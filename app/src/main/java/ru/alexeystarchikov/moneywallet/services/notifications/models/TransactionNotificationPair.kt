package ru.alexeystarchikov.moneywallet.services.notifications.models

import ru.alexeystarchikov.moneywallet.eventbus.BusEvent

class TransactionNotificationPair(
    val first: TransactionNotification?,
    val second: TransactionNotification?,
    fromSync: Boolean? = null
) : BusEvent {
    init {
        if (fromSync != null) {
            first?.FromSync = fromSync
            second?.FromSync = fromSync
        }
    }
}
