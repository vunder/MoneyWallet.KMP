package ru.alexeystarchikov.moneywallet

interface NotificationEvent {
    val title: String
    val message: String
}

interface InformationNotification : NotificationEvent
interface WarningNotification : NotificationEvent
interface ErrorNotification : NotificationEvent