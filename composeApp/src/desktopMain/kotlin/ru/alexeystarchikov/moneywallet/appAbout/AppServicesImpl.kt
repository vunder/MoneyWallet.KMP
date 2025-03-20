package ru.alexeystarchikov.moneywallet.appAbout

import java.awt.Desktop
import java.net.URI

class AppServicesImpl() : AppServices {
    override fun launchEmail(receiver: String, subject: String, body: String) {
        TODO("Not yet implemented")
    }

    override fun openUrl(url: String) {
        Desktop.getDesktop().browse(URI(url))
    }
}