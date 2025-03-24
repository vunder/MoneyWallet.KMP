package ru.alexeystarchikov.moneywallet.appAbout

import platform.Foundation.NSURL
import platform.UIKit.UIApplication

class AppServicesImpl : AppServices {
    override fun launchEmail(receiver: String, subject: String, body: String) {
        TODO("Not yet implemented")
    }

    override fun openUrl(url: String) {
        UIApplication.sharedApplication.openURL(NSURL(fileURLWithPath = url))
    }
}