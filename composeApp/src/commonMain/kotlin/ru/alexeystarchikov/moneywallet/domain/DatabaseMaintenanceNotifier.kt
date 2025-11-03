package ru.alexeystarchikov.moneywallet.domain

interface DatabaseMaintenanceNotifier {
    fun init()
    fun notifyBigText(deeplink: String, title: String, summary: String, text: String)
    fun notify(title: String, message: String)
}
