package ru.alexeystarchikov.moneywallet.appAbout

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

class AppServicesImpl(private val context: Context) : AppServices {
    override fun launchEmail(receiver: String, subject: String, body: String) {
        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = "mailto:".toUri()

            putExtra(Intent.EXTRA_EMAIL, arrayOf(receiver))
            if (subject.isNotBlank())
                putExtra(Intent.EXTRA_SUBJECT, subject)
            if (body.isNotBlank())
                putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(emailIntent, "Send email...").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    override fun openUrl(url: String) {
        val browserIntent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(browserIntent)
    }
}