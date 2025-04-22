package ru.alexeystarchikov.moneywallet.domain

import androidx.compose.runtime.Composable
import kotlinx.io.RawSource

interface AppServices {
    fun launchEmail(receiver: String, subject: String = "", body: String = "")
    fun openUrl(url: String)
    fun openImage(path: String)
    fun getApplicationLogs(): String
    val hasDynamicColors: Boolean
    fun restartApp()
    fun triggerRebirth()

    @Composable
    fun SelectFile(media: String, onSelect: (RawSource) -> Unit, onError: (Throwable) -> Unit)

    @Composable
    fun SelectImage(onSelect: (RawSource) -> Unit, onError: (Throwable) -> Unit)

    fun shareFile(fullPath: String, title: String = "", mediaType: String = "")

    fun cancelNotification(notificationId: Int)
    fun onBackPressed(): Boolean
}