package ru.alexeystarchikov.moneywallet.domain

import kotlin.uuid.Uuid

interface ScheduledTransactionsNotifier {
    fun init()
    fun notify(deeplinkUrl: String, title: String, message: String)
    fun notifyBigText(deeplinkUrl: String, title: String, summary: String, text: String)
}
