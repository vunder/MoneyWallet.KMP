package ru.alexeystarchikov.moneywallet.application

import me.kosert.flowbus.GlobalBus
import platform.Foundation.NSDictionary
import platform.Foundation.NSURL
import platform.Foundation.dictionary
import platform.MessageUI.MFMailComposeViewController
import platform.UIKit.UIApplication
import platform.UIKit.navigationController
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.ToastMessageEvent

class IOSAppServices : AppServices {
    override fun launchEmail(receiver: String, subject: String, body: String) {
        if (MFMailComposeViewController.canSendMail()) {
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
        } else {
//            val emailUrl = "mailto:$receiver?subject=$subject&body=$body"
//            val url = NSURL(string = emailUrl)
//            UIApplication.sharedApplication.openURL(url, NSDictionary.dictionary(), null)
            GlobalBus.post(
                ToastMessageEvent(
                    "Cannot send email\nMaybe email client has no default account",
                    ToastMessageEvent.ToastDurationType.SHORT
                )
            )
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
//        TODO("Not yet implemented")
        return ""
    }

    override val hasDynamicColors: Boolean = false

    override fun restartApp() {
        restartIOSApplicationFunction()
    }

    override fun shareFile(fullPath: String, title: String, mediaType: String) {
        shareFileFunction(fullPath)
    }

    override fun cancelNotification(notificationId: Int) {
//        TODO("Not yet implemented")
    }

    override fun onBackPressed(): Boolean =
        UIApplication.sharedApplication.keyWindow?.rootViewController?.navigationController?.let {
            val poppedView = it.popViewControllerAnimated(true)
            it.viewWillDisappear(true)
            Log.d("", "poppedView=$poppedView")
            return@let poppedView != null
        } ?: false
}

lateinit var restartIOSApplicationFunction: () -> Unit
lateinit var shareFileFunction: (String) -> Unit