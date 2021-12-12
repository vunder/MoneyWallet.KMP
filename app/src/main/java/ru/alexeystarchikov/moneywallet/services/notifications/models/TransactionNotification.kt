package ru.alexeystarchikov.moneywallet.services.notifications.models

data class TransactionNotification(
    var Transaction: TransactionNotificationModel? = null,
    var OtherTransaction: TransactionNotificationModel? = null,
    var FromSync: Boolean = false
)
