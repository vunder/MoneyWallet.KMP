package ru.alexeystarchikov.moneywallet.application

import platform.Contacts.CNAuthorizationStatus
import platform.Contacts.CNAuthorizationStatusAuthorized
import platform.Contacts.CNAuthorizationStatusDenied
import platform.Contacts.CNAuthorizationStatusNotDetermined
import platform.Contacts.CNAuthorizationStatusRestricted
import platform.Contacts.CNContactStore
import platform.Contacts.CNEntityType
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionCarPlay
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.NSObject
import ru.alexeystarchikov.moneywallet.domain.PermissionState
import ru.alexeystarchikov.moneywallet.domain.PermissionsController

class IOSPermissionsController : NSObject(), PermissionsController,
    CLLocationManagerDelegateProtocol {
    override fun openAppSettings() {
        val settingsUrl: NSURL = NSURL.URLWithString(UIApplicationOpenSettingsURLString)!!
        UIApplication.sharedApplication.openURL(settingsUrl, mapOf<Any?, Any>(), null)
    }

    override fun requestNotificationsPermissions() {
        UNUserNotificationCenter.currentNotificationCenter()
            .getNotificationSettingsWithCompletionHandler { status ->
                val statusResult = status?.authorizationStatus ?: UNAuthorizationStatusNotDetermined
                if (statusResult == UNAuthorizationStatusNotDetermined) {
                    UNUserNotificationCenter.currentNotificationCenter()
                        .requestAuthorizationWithOptions(
                            UNAuthorizationOptionSound
                                .or(UNAuthorizationOptionAlert)
                                .or(UNAuthorizationOptionBadge)
                                .or(UNAuthorizationOptionCarPlay)
                        ) { _, _ -> }
                }
            }
    }

    override fun hasContactsPermission(): Boolean {
        val status =
            CNContactStore.authorizationStatusForEntityType(CNEntityType.CNEntityTypeContacts)
        return provideLocationPermission(status) == PermissionState.Granted
    }

    override fun requestContactsPermission(
        granted: () -> Unit,
        declined: (showRational: Boolean) -> Unit
    ) {
        val status =
            CNContactStore.authorizationStatusForEntityType(CNEntityType.CNEntityTypeContacts)
        when (status) {
            CNAuthorizationStatusAuthorized -> granted()

            CNAuthorizationStatusNotDetermined -> {
                CNContactStore().requestAccessForEntityType(CNEntityType.CNEntityTypeContacts) { _, _ ->
                    if (hasContactsPermission())
                        granted()
                    else
                        declined(false)
                }
            }

            CNAuthorizationStatusRestricted -> declined(false)
            CNAuthorizationStatusDenied -> declined(true)
        }
    }

    private fun provideLocationPermission(status: CNAuthorizationStatus): PermissionState {
        return when (status) {
            CNAuthorizationStatusAuthorized,
            CNAuthorizationStatusLimited -> PermissionState.Granted

            CNAuthorizationStatusNotDetermined -> PermissionState.NotDetermined

            CNAuthorizationStatusRestricted -> PermissionState.Denied
            CNAuthorizationStatusDenied -> PermissionState.DeniedAlways
            else -> PermissionState.NotDetermined
        }
    }

    override fun hasLocationPermission(): Boolean {
        val status: CLAuthorizationStatus = CLLocationManager.authorizationStatus()
        return when (status) {
            kCLAuthorizationStatusAuthorizedAlways,
            kCLAuthorizationStatusAuthorizedWhenInUse -> true

            kCLAuthorizationStatusNotDetermined -> false
            kCLAuthorizationStatusDenied,
            kCLAuthorizationStatusRestricted -> false

            else -> error("unknown location authorization status $status")
        }
    }

    override fun requestLocationPermission(
        granted: () -> Unit,
        declined: (showRational: Boolean) -> Unit
    ) {
        val locationManager = CLLocationManager()
        locationManager.delegate = this
        grantedCallback = granted
        declinedCallback = declined
        locationManager.requestWhenInUseAuthorization()
    }

    private var grantedCallback: (() -> Unit)? = null
    private var declinedCallback: ((showRational: Boolean) -> Unit)? = null

    override fun locationManager(
        manager: CLLocationManager,
        didChangeAuthorizationStatus: CLAuthorizationStatus
    ) {
        manager.delegate = null
        when (didChangeAuthorizationStatus) {
            kCLAuthorizationStatusAuthorizedAlways,
            kCLAuthorizationStatusAuthorizedWhenInUse -> grantedCallback?.invoke()

            kCLAuthorizationStatusNotDetermined -> declinedCallback?.invoke(true)

            kCLAuthorizationStatusDenied,
            kCLAuthorizationStatusRestricted -> declinedCallback?.invoke(false)

            else -> error("unknown location authorization status $didChangeAuthorizationStatus")
        }
        grantedCallback = null
        declinedCallback = null
    }
}

private const val CNAuthorizationStatusLimited: Long = 4
