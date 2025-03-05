package ru.alexeystarchikov.moneywallet.services.notifications.models

import kotlinx.serialization.Serializable

@Serializable
data class TransactionNotification(
    var Transaction: TransactionNotificationModel? = null,
    var OtherTransaction: TransactionNotificationModel? = null
)
