package ru.alexeystarchikov.moneywallet.domain

interface AppServices {
    fun launchEmail(receiver: String, subject: String = "", body: String = "")
    fun openUrl(url: String)
    fun getApplicationLogs(): String
    val hasDynamicColors: Boolean
    fun restartApp()
}