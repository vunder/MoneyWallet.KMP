package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.flow.first
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.notifications_backup_quota_control
import moneywallet.composeapp.generated.resources.notifications_backup_signin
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
    private val databasePreferences: DatabasePreferenceAccessor
) : DatabaseBackupNotifier {
    private lateinit var notificationId: String

    override suspend fun init() {
        notificationId = Uuid.new().asString()

        val signinActionText = getString(Res.string.notifications_backup_signin)
        val signinAction = UNNotificationAction.actionWithIdentifier(
            SIGNIN_ACTION,
            signinActionText,
            UNNotificationActionOptionNone
        )
        val signinCategory = UNNotificationCategory.categoryWithIdentifier(
            SIGNIN_CATEGORY,
            listOf(signinAction),
            emptyList<String>(),
            "",
            UNNotificationCategoryOptionCustomDismissAction
        )

        val quotaActionText = getString(Res.string.notifications_backup_quota_control)
        val quotaAction = UNNotificationAction.actionWithIdentifier(
            QUOTA_ACTION,
            quotaActionText,
            UNNotificationActionOptionNone
        )
        val quotaCategory = UNNotificationCategory.categoryWithIdentifier(
            QUOTA_CATEGORY,
            listOf(quotaAction),
            emptyList<String>(),
            "",
            UNNotificationCategoryOptionCustomDismissAction
        )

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
            .setNotificationCategories(setOf(signinCategory, quotaCategory, cancelCategory))
    }

    override suspend fun update(title: String, text: String, p: Any) {
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(text)
            setSound(UNNotificationSound.defaultSound)
            setThreadIdentifier("database-backup")
            setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelPassive)
//            setLaunchImageName(R.drawable.ic_stat_tile)
            setCategoryIdentifier(CANCEL_CATEGORY)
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
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(text)
            setSubtitle(platform.formatNumber(progress / max.toFloat() * 100.0, 2) + "%")
            setSound(UNNotificationSound.defaultSound)
            setThreadIdentifier("database-backup")
            setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelPassive)
//            setLaunchImageName(R.drawable.ic_stat_tile)
            setCategoryIdentifier(CANCEL_CATEGORY)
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

    override suspend fun quotaError(title: String, text: String) {
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(text)
            setSound(UNNotificationSound.defaultSound)
            setThreadIdentifier("database-backup")
            setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelTimeSensitive)
//            setLaunchImageName(R.drawable.ic_stat_tile)
            if (databasePreferences.autoBackupAuthProviderFlow.first() == AuthProvider.Microsoft)
                setUserInfo(mapOf("deeplink" to "https://onedrive.live.com/?v=managestorage"))
            else
                setUserInfo(mapOf("deeplink" to "https://disk.yandex.ru/client/memory-management"))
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
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(text)
            setSound(UNNotificationSound.defaultSound)
            setThreadIdentifier("database-backup")
            setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelTimeSensitive)
//            setLaunchImageName(R.drawable.ic_stat_tile)
            setCategoryIdentifier(SIGNIN_CATEGORY)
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
                Log.e("IOSDatabaseBackupNotifier", "notify finish: $error")
            }
    }

    override fun cancel() {
        UNUserNotificationCenter.currentNotificationCenter()
            .removePendingNotificationRequestsWithIdentifiers(listOf(notificationId))
    }

    companion object {
        const val SIGNIN_ACTION = "BACKUP_SIGNIN_ACTION"
        const val SIGNIN_CATEGORY = "BACKUP_SIGNIN"
        const val QUOTA_ACTION = "BACKUP_QUOTA_ACTION"
        const val QUOTA_CATEGORY = "BACKUP_QUOTA"
        const val CANCEL_ACTION = "BACKUP_CANCEL_ACTION"
        const val CANCEL_CATEGORY = "BACKUP_CANCEL"
    }
}
