package ru.alexeystarchikov.moneywallet.domain

import kotlin.uuid.Uuid

interface ScheduledTransactionsNotifier {
    fun init()
    fun notifyAutoExecutedTransaction(id: Uuid, deeplinkUrl: String, title: String, message: String)
    fun notifyAutoExecutedInterestTransaction(
        id: Uuid,
        deeplinkUrl: String,
        title: String,
        message: String
    )

    fun notifySchedule(deeplinkUrl: String, title: String, message: String, subMessage: String)
}
