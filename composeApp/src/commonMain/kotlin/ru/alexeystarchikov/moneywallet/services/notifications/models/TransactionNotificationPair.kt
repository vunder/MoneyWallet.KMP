package ru.alexeystarchikov.moneywallet.services.notifications.models

import kotlinx.serialization.Serializable

@Serializable
class TransactionNotificationPair(
    val first: TransactionNotification?,
    val second: TransactionNotification?
)