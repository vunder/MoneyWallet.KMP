package ru.alexeystarchikov.moneywallet.application

import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.domain.ScheduledTransactionsNotifier
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.new
import kotlin.uuid.Uuid

class IOSScheduledTransactionsNotifier() : ScheduledTransactionsNotifier {
    override fun init() {
//        val name =
//            applicationContext.getString(R.string.notifications_schedule_execution_channel_name)
//        val descriptionText =
//            applicationContext.getString(R.string.notifications_schedule_execution_channel_description)
//        val importance = NotificationManager.IMPORTANCE_DEFAULT
//        val channel = NotificationChannel(CHANNEL_ID, name, importance)
//        channel.setShowBadge(false)
//        channel.description = descriptionText
//        // Register the channel with the system
//        val notificationManager =
//            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
//        notificationManager.createNotificationChannel(channel)
    }

    override fun notifyAutoExecutedTransaction(
        id: Uuid,
        deeplinkUrl: String,
        title: String,
        message: String
    ) {
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(message)
            setSound(UNNotificationSound.defaultSound)
            setUserInfo(mapOf("deeplink" to deeplinkUrl))
            setTargetContentIdentifier("schedule-auto-execute")
            setCategoryIdentifier("schedule")
//            setLaunchImageName(R.drawable.ic_stat_tile)
        }

        // show this notification five seconds from now
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(5.0, false)
        val request = UNNotificationRequest.requestWithIdentifier(id.asString(), content, trigger)

        // add our notification request
        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(request) { error ->
                Log.e("IOSScheduledTransactionsNotifier", "notifyAutoExecutedTransaction: $error")
            }
    }

    override fun notifyAutoExecutedInterestTransaction(
        id: Uuid,
        deeplinkUrl: String,
        title: String,
        message: String
    ) {
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(message)
            setSound(UNNotificationSound.defaultSound)
            setUserInfo(mapOf("deeplink" to deeplinkUrl))
            setTargetContentIdentifier("schedule-account-interest")
            setCategoryIdentifier("schedule")
//            setLaunchImageName(R.drawable.ic_stat_tile)
        }

        // show this notification five seconds from now
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(5.0, false)
        val request = UNNotificationRequest.requestWithIdentifier(id.asString(), content, trigger)

        // add our notification request
        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(request) { error ->
                Log.e(
                    "IOSScheduledTransactionsNotifier",
                    "notifyAutoExecutedInterestTransaction: $error"
                )
            }
    }

    override fun notifySchedule(
        deeplinkUrl: String,
        title: String,
        message: String,
        subMessage: String
    ) {
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(message)
            setSubtitle(subMessage)
            setSound(UNNotificationSound.defaultSound)
            setUserInfo(mapOf("deeplink" to deeplinkUrl))
            setTargetContentIdentifier("schedule")
            setCategoryIdentifier("schedule")
//            setLaunchImageName(R.drawable.ic_stat_tile)
        }

        // show this notification five seconds from now
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(5.0, false)
        val request =
            UNNotificationRequest.requestWithIdentifier(Uuid.new().asString(), content, trigger)

        // add our notification request
        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(request) { error ->
                Log.e("IOSScheduledTransactionsNotifier", "notifySchedule: $error")
            }
    }
}
