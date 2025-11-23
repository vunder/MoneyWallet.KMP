package ru.alexeystarchikov.moneywallet.application

import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationInterruptionLevel
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.domain.DatabaseMaintenanceNotifier
import kotlin.random.Random

class IOSDatabaseMaintenanceNotifier() : DatabaseMaintenanceNotifier {
    override suspend fun init() {
    }

    override fun notify(title: String, message: String) {
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(message)
            setSound(UNNotificationSound.defaultSound)
            setThreadIdentifier("database-maintenance")
            setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelTimeSensitive)
//            setLaunchImageName(R.drawable.ic_stat_tile)
        }

        // show this notification five seconds from now
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(0.1, false)
        val request = UNNotificationRequest.requestWithIdentifier(
            Random.nextInt().toString(),
            content,
            trigger
        )

        // add our notification request
        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(request) { error ->
                Log.e("IOSDatabaseMaintenanceNotifier", "notify: $error")
            }
    }

    override fun notifyBigText(deeplink: String, title: String, summary: String, text: String) {
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(text)
            setSubtitle(summary)
            setSound(UNNotificationSound.defaultSound)
            setUserInfo(mapOf("deeplink" to deeplink))
            setThreadIdentifier("database-maintenance")
            setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelTimeSensitive)
//            setLaunchImageName(R.drawable.ic_stat_tile)
        }

        // show this notification five seconds from now
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(0.1, false)
        val request = UNNotificationRequest.requestWithIdentifier(deeplink, content, trigger)

        // add our notification request
        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(request) { error ->
                Log.e("IOSDatabaseMaintenanceNotifier", "notifyBigText: $error")
            }
    }
}
