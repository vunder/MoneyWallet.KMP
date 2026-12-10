package ru.alexeystarchikov.moneywallet.application

import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_cancel
import org.jetbrains.compose.resources.getString
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationAction
import platform.UserNotifications.UNNotificationActionOptionNone
import platform.UserNotifications.UNNotificationCategory
import platform.UserNotifications.UNNotificationCategoryOptionCustomDismissAction
import platform.UserNotifications.UNNotificationInterruptionLevel
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.domain.DatabaseBackupNotifier
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.new
import kotlin.uuid.Uuid

class IOSDatabaseBackupNotifier(
    private val platform: Platform,
    // automatic background backup: no progress, silent success, so the device stays idle and iOS keeps the task running
    private val quiet: Boolean = false
) : DatabaseBackupNotifier {
    private lateinit var notificationId: String

    var lastError: String = ""
        private set

    override suspend fun init() {
        notificationId = Uuid.new().asString()

        val cancelActionText = getString(Res.string.dialog_cancel)
        val cancelAction = UNNotificationAction.actionWithIdentifier(
            CANCEL_ACTION,
            cancelActionText,
            UNNotificationActionOptionNone
        )
        val cancelCategory = UNNotificationCategory.categoryWithIdentifier(
            CANCEL_CATEGORY,
            listOf(cancelAction),
            emptyList<String>(),
            "",
            UNNotificationCategoryOptionCustomDismissAction
        )

        UNUserNotificationCenter.currentNotificationCenter()
            .setNotificationCategories(setOf(cancelCategory))
    }

    override suspend fun update(title: String, text: String, p: Any) {
        if (quiet) return
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(text)
            setThreadIdentifier("database-backup")
            setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelPassive)
//            setLaunchImageName(R.drawable.ic_stat_tile)
            setCategoryIdentifier(CANCEL_CATEGORY)
            setUserInfo(silent)
        }

        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(0.1, false)
        val request = UNNotificationRequest.requestWithIdentifier(
            notificationId,
            content,
            trigger
        )

        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(request) { error ->
                Log.e("IOSDatabaseBackupNotifier", "notify update: $error")
            }
    }

    override suspend fun progress(title: String, text: String, progress: Int, max: Int, p: Any) {
        if (quiet) return
        val progressText = platform.formatNumber(
            (progress / max.toFloat() * 100.0).coerceAtMost(100.0),
            2
        ) + "%"

        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(text)
            setSubtitle(progressText)
            setThreadIdentifier("database-backup")
            setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelPassive)
//            setLaunchImageName(R.drawable.ic_stat_tile)
            setCategoryIdentifier(CANCEL_CATEGORY)
            setUserInfo(silent)
        }

        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(0.1, false)
        val request = UNNotificationRequest.requestWithIdentifier(
            notificationId,
            content,
            trigger
        )

        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(request) { error ->
                Log.e("IOSDatabaseBackupNotifier", "notify progress: $error")
            }
    }

    override fun genericError(title: String, text: String, subText: String) {
        lastError = listOf(text, subText).filter { it.isNotBlank() }.joinToString(" ")
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(text)
            if (subText.isNotBlank())
                setSubtitle(subText)
            setSound(UNNotificationSound.defaultSound)
            setThreadIdentifier("database-backup")
            setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelTimeSensitive)
//            setLaunchImageName(R.drawable.ic_stat_tile)
        }

        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(0.1, false)
        val request = UNNotificationRequest.requestWithIdentifier(
            notificationId,
            content,
            trigger
        )

        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(request) { error ->
                Log.e("IOSDatabaseBackupNotifier", "notify genericError: $error")
            }
    }

    // user-initiated: Notification Center only, no banner or sound
    override fun cancelled(title: String, text: String) {
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(text)
            setThreadIdentifier("database-backup")
            setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelPassive)
            setUserInfo(silent)
        }

        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(0.1, false)
        val request = UNNotificationRequest.requestWithIdentifier(notificationId, content, trigger)

        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(request) { error ->
                Log.e("IOSDatabaseBackupNotifier", "notify cancelled: $error")
            }
    }

    override suspend fun quotaError(title: String, text: String) {
        lastError = text
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(text)
            setSound(UNNotificationSound.defaultSound)
            setThreadIdentifier("database-backup")
            setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelTimeSensitive)
//            setLaunchImageName(R.drawable.ic_stat_tile)
            setUserInfo(mapOf("deeplink" to "mwapp://quota-error"))
        }

        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(0.1, false)
        val request = UNNotificationRequest.requestWithIdentifier(
            notificationId,
            content,
            trigger
        )

        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(request) { error ->
                Log.e("IOSDatabaseBackupNotifier", "notify quotaError: $error")
            }
    }

    override suspend fun signinError(title: String, text: String) {
        lastError = text
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(text)
            setSound(UNNotificationSound.defaultSound)
            setThreadIdentifier("database-backup")
            setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelTimeSensitive)
//            setLaunchImageName(R.drawable.ic_stat_tile)
            setUserInfo(mapOf("deeplink" to "mwapp://backup-sign-in-error"))
        }

        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(0.1, false)
        val request = UNNotificationRequest.requestWithIdentifier(
            notificationId,
            content,
            trigger
        )

        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(request) { error ->
                Log.e("IOSDatabaseBackupNotifier", "notify signinError: $error")
            }
    }

    override fun finish(title: String, text: String, subText: String) {
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(text)
            if (subText.isNotBlank())
                setSubtitle(subText)
            if (!quiet) setSound(UNNotificationSound.defaultSound)
            if (quiet) setUserInfo(silent)
            setThreadIdentifier("database-backup")
            setInterruptionLevel(
                if (quiet) UNNotificationInterruptionLevel.UNNotificationInterruptionLevelPassive
                else UNNotificationInterruptionLevel.UNNotificationInterruptionLevelTimeSensitive
            )
//            setLaunchImageName(R.drawable.ic_stat_tile)
        }

        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(0.1, false)
        val request = UNNotificationRequest.requestWithIdentifier(
            notificationId,
            content,
            trigger
        )

        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(request) { error ->
                Log.e("IOSDatabaseBackupNotifier", "notify finish: $error")
            }
    }

    fun gaveUp(title: String, text: String) {
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(text)
            setSound(UNNotificationSound.defaultSound)
            setThreadIdentifier("database-backup")
            setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelTimeSensitive)
            setUserInfo(mapOf("deeplink" to "mwapp://prefs/database_preferences"))
        }

        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(0.1, false)
        val request = UNNotificationRequest.requestWithIdentifier(
            Uuid.new().asString(),
            content,
            trigger
        )

        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(request) { error ->
                Log.e("IOSDatabaseBackupNotifier", "notify gaveUp: $error")
            }
    }

    override fun cancel() {
        UNUserNotificationCenter.currentNotificationCenter()
            .removePendingNotificationRequestsWithIdentifiers(listOf(notificationId))
    }

    companion object {
        private val silent: Map<Any?, Any?> =
            mapOf(ForegroundNotificationPresentation.KEY to ForegroundNotificationPresentation.SILENT)

        const val CANCEL_ACTION = "BACKUP_CANCEL_ACTION"
        const val CANCEL_CATEGORY = "BACKUP_CANCEL"
    }
}
