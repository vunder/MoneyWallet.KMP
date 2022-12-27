package ru.alexeystarchikov.moneywallet.services.notifications.models

class TransactionNotificationPair(
    val first: TransactionNotification?,
    val second: TransactionNotification?,
    fromSync: Boolean? = null
) {
    init {
        if (fromSync != null) {
            first?.FromSync = fromSync
            second?.FromSync = fromSync
        }
    }
}
