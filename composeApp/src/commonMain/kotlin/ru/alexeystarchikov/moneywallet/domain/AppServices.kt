package ru.alexeystarchikov.moneywallet.domain

interface AppServices {
    fun launchEmail(receiver: String, subject: String = "", body: String = "")
    fun launchEmailWithAttachment(receiver: String, subject: String, body: String, attachmentPath: String)
    fun openUrl(url: String)
    fun openImage(path: String)
    fun getApplicationLogs(): String
    val hasDynamicColors: Boolean
    fun restartApp()

    fun shareFile(fullPath: String, title: String = "", mediaType: String = "")

    fun cancelNotification(notificationId: Int)
    fun onBackPressed(): Boolean
}