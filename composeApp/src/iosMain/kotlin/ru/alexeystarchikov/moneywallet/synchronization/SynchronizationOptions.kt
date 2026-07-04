package ru.alexeystarchikov.moneywallet.synchronization

import ru.alexeystarchikov.moneywallet.domain.NotificationSyncConflictResolution

@ConsistentCopyVisibility
data class SynchronizationOptions internal constructor(
    val userId: String = "",
    val authHeader: String = "",
    val syncType: Int,
    val jobType: String,
    val hideEmptyNotifications: Boolean = false,
    val forceHideNotifications: Boolean = false,
    val wifiOnly: Boolean,
    val tags: String = ""
) {
    companion object {
        fun manual(
            userId: String,
            authHeader: String
        ) = SynchronizationOptions(
            userId = userId,
            authHeader = authHeader,
            syncType = SYNC_UNKNOWN,
            jobType = MANUAL_SYNC,
            wifiOnly = false
        )

        fun auto(
            userId: String,
            authHeader: String,
            wifiOnly: Boolean,
            tags: String = ""
        ) = SynchronizationOptions(
            userId = userId,
            authHeader = authHeader,
            syncType = SYNC_UNKNOWN,
            jobType = AUTO_SYNC,
            forceHideNotifications = true,
            wifiOnly = wifiOnly,
            tags = tags
        )

        fun periodic(
            userId: String,
            authHeader: String,
            wifiOnly: Boolean
        ) = SynchronizationOptions(
            userId = userId,
            authHeader = authHeader,
            syncType = SYNC_UNKNOWN,
            jobType = PERIODIC_SYNC,
            forceHideNotifications = false,
            hideEmptyNotifications = true,
            wifiOnly = wifiOnly
        )

        fun continueReplace(resolution: NotificationSyncConflictResolution) =
            SynchronizationOptions(
                userId = resolution.userId,
                authHeader = resolution.authHeader,
                syncType = SYNC_REPLACE_DATA_FROM_SERVER,
                jobType = resolution.jobType,
                hideEmptyNotifications = resolution.hideEmptyNotifications,
                forceHideNotifications = resolution.forceHideNotifications,
                wifiOnly = resolution.wifiOnly
            )

        fun continueNormal(resolution: NotificationSyncConflictResolution) = SynchronizationOptions(
            userId = resolution.userId,
            authHeader = resolution.authHeader,
            syncType = SYNC_NORMAL,
            jobType = resolution.jobType,
            hideEmptyNotifications = resolution.hideEmptyNotifications,
            forceHideNotifications = resolution.forceHideNotifications,
            wifiOnly = resolution.wifiOnly
        )

        val SYNC_UNKNOWN = 0
        val SYNC_NORMAL = 1
        val SYNC_REPLACE_DATA_FROM_SERVER = 2

        val AUTO_SYNC = "auto"
        val MANUAL_SYNC = "manual"
        val PERIODIC_SYNC = "periodic"
    }
}
