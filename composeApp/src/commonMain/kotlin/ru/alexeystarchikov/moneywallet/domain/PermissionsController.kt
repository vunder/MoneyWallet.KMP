package ru.alexeystarchikov.moneywallet.domain

enum class PermissionState {

    /**
     * Starting state for each permission.
     */
    NotDetermined,

    /**
     * Android-only. This could mean [NotDetermined] or [DeniedAlways], but the OS doesn't
     * expose which of the two it is in all scenarios.
     */
    NotGranted,

    Granted,

    /**
     * Android-only.
     */
    Denied,

    /**
     * On Android only applicable to Push Notifications.
     */
    DeniedAlways
}

interface PermissionsController {
    fun openAppSettings()

    fun requestNotificationsPermissions()

    fun hasContactsPermission(): Boolean

    fun requestContactsPermission(granted: () -> Unit, declined: (showRational: Boolean) -> Unit)

    fun hasLocationPermission(): Boolean
    fun isLocationPermissionAlwaysDenied(): Boolean
    fun shouldShowLocationRationalDialog(): Boolean

    fun requestLocationPermission(granted: () -> Unit, declined: (showRational: Boolean) -> Unit)
}