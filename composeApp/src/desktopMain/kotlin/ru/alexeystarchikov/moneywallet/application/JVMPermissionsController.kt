package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.domain.PermissionsController

class JVMPermissionsController : PermissionsController {
    override fun openAppSettings() {
//        TODO("Not yet implemented")
    }

    override fun canShowNotifications(): Flow<Boolean> = flowOf(true)

    override fun requestNotificationsPermissions() {
//        TODO("Not yet implemented")
    }

    override fun hasContactsPermission(): Boolean = true

    override fun shouldShowContactsRationalDialog(): Boolean = true

    override fun requestContactsPermission(
        granted: () -> Unit,
        declined: (showRational: Boolean) -> Unit
    ) {
        granted()
    }

    override fun hasLocationPermission(): Boolean = true
    override fun isLocationPermissionAlwaysDenied(): Boolean = false
    override fun shouldShowLocationRationalDialog(): Boolean = false

    override fun requestLocationPermission(
        granted: () -> Unit,
        declined: (showRational: Boolean) -> Unit
    ) {
        granted()
    }

    override fun hasAnalyticsPermission(): Boolean = true

    override fun requestAnalyticsPermission() {
//        TODO("Not yet implemented")
    }
}
