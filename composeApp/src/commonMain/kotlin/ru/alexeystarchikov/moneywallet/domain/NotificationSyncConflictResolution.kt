package ru.alexeystarchikov.moneywallet.domain

sealed class NotificationSyncConflictResolution(
    val userId: String,
    val authHeader: String,
    val jobType: String,
    val hideEmptyNotifications: Boolean = false,
    val forceHideNotifications: Boolean = false,
    val wifiOnly: Boolean
) {
    class Request(
        userId: String,
        authHeader: String,
        jobType: String,
        hideEmptyNotifications: Boolean,
        forceHideNotifications: Boolean,
        wifiOnly: Boolean
    ) : NotificationSyncConflictResolution(
        userId,
        authHeader,
        jobType,
        hideEmptyNotifications,
        forceHideNotifications,
        wifiOnly
    )

    class ReplaceData(request: NotificationSyncConflictResolution) :
        NotificationSyncConflictResolution(
            request.userId,
            request.authHeader,
            request.jobType,
            request.hideEmptyNotifications,
            request.forceHideNotifications,
            request.wifiOnly
        )

    class NormalSync(request: NotificationSyncConflictResolution) :
        NotificationSyncConflictResolution(
            request.userId,
            request.authHeader,
            request.jobType,
            request.hideEmptyNotifications,
            request.forceHideNotifications,
            request.wifiOnly
        )
}