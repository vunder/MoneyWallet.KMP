package ru.alexeystarchikov.moneywallet.appAbout

interface AppServices {
    fun launchEmail(receiver: String, subject: String = "", body: String = "")
    fun openUrl(url: String)
}