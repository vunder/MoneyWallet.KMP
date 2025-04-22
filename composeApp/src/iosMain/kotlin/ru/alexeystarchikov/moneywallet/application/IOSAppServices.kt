package ru.alexeystarchikov.moneywallet.application

import androidx.compose.runtime.Composable
import kotlinx.io.RawSource
import platform.Foundation.NSDictionary
import platform.Foundation.NSURL
import platform.Foundation.dictionary
import platform.MessageUI.MFMailComposeViewController
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.navigationController
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.domain.AppServices

class IOSAppServices : AppServices {
    override fun launchEmail(receiver: String, subject: String, body: String) {
        val emailUrl = "mailto:$receiver?subject=$subject&body=$body"
//        val url = NSURL(string = emailUrl)
//        UIApplication.sharedApplication.openURL(url, NSDictionary.dictionary(), null)
        val mf = MFMailComposeViewController()
        mf.setSubject(subject)
        mf.setMessageBody(body, false)
        mf.setToRecipients(listOf(receiver))
        try {
            UIApplication.sharedApplication.keyWindow?.rootViewController?.presentViewController(
                mf, animated = true, completion = null
            )
        } catch (e: Throwable) {
            Log.e("", "Error sending email", e)
        }
    }

    override fun openUrl(url: String) {
        UIApplication.sharedApplication.openURL(
            NSURL(string = url),
            NSDictionary.dictionary(),
            null
        )
    }

    override fun openImage(path: String) {
        UIApplication.sharedApplication.openURL(
            NSURL(string = path),
            NSDictionary.dictionary(),
            null
        )
    }

    override fun getApplicationLogs(): String {
        TODO("Not yet implemented")
    }

    override val hasDynamicColors: Boolean = false

    override fun restartApp() {
        TODO("Not yet implemented")
    }

    override fun triggerRebirth() {
        TODO("Not yet implemented")
    }

    @Composable
    override fun SelectImage(onSelect: (RawSource) -> Unit, onError: (Throwable) -> Unit) {
        TODO("Not yet implemented")
    }

    @Composable
    override fun SelectFile(
        media: String,
        onSelect: (RawSource) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        TODO("Not yet implemented")
    }

    override fun shareFile(fullPath: String, title: String, mediaType: String) {
        val fileUrl = NSURL.fileURLWithPath(fullPath)
        val activityViewController = UIActivityViewController(listOf(fileUrl), null)
        UIApplication.sharedApplication.keyWindow?.rootViewController?.presentViewController(
            activityViewController, animated = true, completion = null
        )
    }

    override fun cancelNotification(notificationId: Int) {
        TODO("Not yet implemented")
    }

    override fun onBackPressed(): Boolean =
        UIApplication.sharedApplication.keyWindow?.rootViewController?.navigationController?.let {
            val poppedView = it.popViewControllerAnimated(true)
            it.viewWillDisappear(true)
            Log.d("", "poppedView=$poppedView")
            return poppedView != null
        } ?: run { return false }
}