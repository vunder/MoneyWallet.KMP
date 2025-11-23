package ru.alexeystarchikov.moneywallet.domain

interface DatabaseMaintenanceNotifier {
    suspend fun init()
    fun notifyBigText(deeplink: String, title: String, summary: String, text: String)
    fun notify(title: String, message: String)
}
