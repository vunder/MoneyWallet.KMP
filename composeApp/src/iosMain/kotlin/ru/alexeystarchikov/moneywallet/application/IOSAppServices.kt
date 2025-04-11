package ru.alexeystarchikov.moneywallet.application

import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import ru.alexeystarchikov.moneywallet.domain.AppServices

class IOSAppServices : AppServices {
    override fun launchEmail(receiver: String, subject: String, body: String) {
        val emailUrl = "mailto:$receiver?subject=$subject&body=$body"
        val url = NSURL(string = emailUrl)
        UIApplication.sharedApplication.openURL(url)
    }

    override fun openUrl(url: String) {
        UIApplication.sharedApplication.openURL(NSURL(fileURLWithPath = url))
    }

    override fun getApplicationLogs(): String {
        TODO("Not yet implemented")
    }

    override val hasDynamicColors: Boolean = false
}