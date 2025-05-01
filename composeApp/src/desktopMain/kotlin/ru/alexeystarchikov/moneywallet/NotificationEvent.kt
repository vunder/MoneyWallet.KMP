package ru.alexeystarchikov.moneywallet

interface NotificationEvent {
    val title: String
    val message: String
}

data class InformationNotification(override val title: String, override val message: String) :
    NotificationEvent

data class WarningNotification(override val title: String, override val message: String) :
    NotificationEvent

data class ErrorNotification(override val title: String, override val message: String) :
    NotificationEvent