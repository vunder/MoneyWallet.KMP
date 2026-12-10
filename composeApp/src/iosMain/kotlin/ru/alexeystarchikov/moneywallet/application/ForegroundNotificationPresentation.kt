package ru.alexeystarchikov.moneywallet.application

// How a notification is shown while the app is in the foreground (iOS willPresent)
data class ForegroundPresentation(
    val banner: Boolean,
    val list: Boolean,
    val sound: Boolean
)

object ForegroundNotificationPresentation {
    // userInfo key a notification sets to choose its foreground presentation
    const val KEY = "presentation"

    // progress and quiet notifications: Notification Center only, no banner or sound
    const val SILENT = "silent"

    private val alert = ForegroundPresentation(banner = true, list = true, sound = true)
    private val listOnly = ForegroundPresentation(banner = false, list = true, sound = false)
    private val bannerOnly = ForegroundPresentation(banner = true, list = false, sound = false)

    fun resolve(threadIdentifier: String, presentation: String?): ForegroundPresentation {
        if (presentation == SILENT) return listOnly
        return when (threadIdentifier) {
            "database-backup" -> alert
            "schedule", "database-maintenance" -> bannerOnly
            else -> listOnly
        }
    }
}
