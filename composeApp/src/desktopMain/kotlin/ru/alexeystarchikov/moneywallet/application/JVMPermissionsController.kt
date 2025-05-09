package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.PermissionsController

class JVMPermissionsController : PermissionsController {
    override fun openAppSettings() {
//        TODO("Not yet implemented")
    }

    override fun requestNotificationsPermissions() {
//        TODO("Not yet implemented")
    }

    override fun hasContactsPermission(): Boolean = false

    override fun requestContactsPermission(
        granted: () -> Unit,
        declined: (showRational: Boolean) -> Unit
    ) {
        declined(false)
    }

    override fun hasLocationPermission(): Boolean = false
    override fun isLocationPermissionAlwaysDenied(): Boolean = true

    override fun requestLocationPermission(
        granted: () -> Unit,
        declined: (showRational: Boolean) -> Unit
    ) {
        declined(false)
    }
}