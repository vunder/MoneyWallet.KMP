package ru.alexeystarchikov.moneywallet.appAbout

import platform.Foundation.NSURL
import platform.UIKit.UIApplication

class AppServicesImpl : AppServices {
    override fun launchEmail(receiver: String, subject: String, body: String) {
        val emailUrl = "mailto:$receiver?subject=$subject&body=$body"
        val url = NSURL(string = emailUrl)
        UIApplication.sharedApplication.openURL(url)
    }

    override fun openUrl(url: String) {
        UIApplication.sharedApplication.openURL(NSURL(fileURLWithPath = url))
    }
}