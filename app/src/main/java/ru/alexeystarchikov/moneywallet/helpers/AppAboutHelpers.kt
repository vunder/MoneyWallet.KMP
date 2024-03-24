package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION

object AppAboutHelpers {
    fun sendEmail(context: Context, isProVersion: Boolean) {
        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
            val subject = String.format("#MoneyWallet %s support request", BuildConfig.VERSION_NAME)
            val body = buildString(500) {
                append("App ").appendLine(BuildConfig.VERSION_NAME)
                append("Android ").append(Build.VERSION.RELEASE).append(" SDK")
                    .appendLine(Build.VERSION.SDK_INT)
                appendLine("${Build.MANUFACTURER}, ${Build.MODEL} Platform ${BuildConfig.FLAVOR} ")
                append("Flavor=").appendLine(BuildConfig.FLAVOR)
                appendLine(if (isProVersion) "Pro" else "(NoPro)")
                append("DB_VERSION=").appendLine(DB_VERSION)
//                database.openHelper.readableDatabase.query("SELECT Date, VersionMajor, VersionMinor, AndroidVersion  FROM Version ORDER BY VersionMajor DESC, VersionMinor DESC, AndroidVersion DESC")
//                    .use { cursor ->
//                        if (cursor.moveToNext()) {
//                                append("Last DB update: ")
//                                append("Date=").append(cursor.getString(0)).append(", ")
//                                append("VersionMajor=").append(cursor.getInt(1)).append(", ")
//                                append("VersionMinor=").append(cursor.getInt(2)).append(", ")
//                                append("AndroidVersion=").appendLine(cursor.getInt(3))
//                        }
//                    }
            }

            data = Uri.parse("mailto:")

            putExtra(Intent.EXTRA_EMAIL, arrayOf("support@money-wallet.net"))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(emailIntent, "Send email..."))
    }

    fun iconAuthorEmail(context: Context) {
        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf("spider3220@outlook.com"))
        }
        context.startActivity(Intent.createChooser(emailIntent, "Send email..."))
    }

    fun openVkPage(context: Context) {
        val browserIntent =
            Intent(Intent.ACTION_VIEW, Uri.parse("http://vk.com/MoneyWallet"))
        context.startActivity(browserIntent)
    }

    fun openFbPage(context: Context) {
        val browserIntent =
            Intent(Intent.ACTION_VIEW, Uri.parse(context.getString(R.string.prefs_app_web_site_fb)))
        context.startActivity(browserIntent)
    }
}
