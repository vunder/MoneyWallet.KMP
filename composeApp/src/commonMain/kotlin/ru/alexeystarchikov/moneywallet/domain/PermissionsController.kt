package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow

interface PermissionsController {
    fun openAppSettings()

    fun canShowNotifications(): Flow<Boolean>
    fun requestNotificationsPermissions()

    fun hasContactsPermission(): Boolean
    fun shouldShowContactsRationalDialog(): Boolean
    fun requestContactsPermission(granted: () -> Unit, declined: (showRational: Boolean) -> Unit)

    fun hasLocationPermission(): Boolean
    fun isLocationPermissionAlwaysDenied(): Boolean
    fun shouldShowLocationRationalDialog(): Boolean
    fun requestLocationPermission(granted: () -> Unit, declined: (showRational: Boolean) -> Unit)

    fun hasAnalyticsPermission(): Boolean
    fun requestAnalyticsPermission()
}
