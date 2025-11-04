package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import platform.AppTrackingTransparency.ATTrackingManager
import platform.Contacts.CNAuthorizationStatus
import platform.Contacts.CNAuthorizationStatusAuthorized
import platform.Contacts.CNAuthorizationStatusDenied
import platform.Contacts.CNAuthorizationStatusNotDetermined
import platform.Contacts.CNAuthorizationStatusRestricted
import platform.Contacts.CNContactStore
import platform.Contacts.CNEntityType
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted
import platform.Foundation.NSBundle
import platform.Foundation.NSDictionary
import platform.Foundation.NSURL
import platform.Foundation.dictionary
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionCarPlay
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNUserNotificationCenter
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.domain.PermissionsController
import kotlin.coroutines.CoroutineContext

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

class IOSPermissionsController : PermissionsController, AutoCloseable {
    override fun openAppSettings() {
        val settingsUrl: NSURL = NSURL.URLWithString(UIApplicationOpenSettingsURLString)!!
        UIApplication.sharedApplication.openURL(settingsUrl, mapOf<Any?, Any>(), null)
    }

    override fun canShowNotifications(): Flow<Boolean> {
        val channel = Channel<Boolean>()
        UNUserNotificationCenter.currentNotificationCenter()
            .getNotificationSettingsWithCompletionHandler { status ->
                val statusResult = status?.authorizationStatus ?: UNAuthorizationStatusNotDetermined
                CoroutineScope(Dispatchers.Unconfined).launch {
                    channel.send(statusResult == UNAuthorizationStatusAuthorized)
                }
            }
        return channel.receiveAsFlow()
    }

    override fun requestNotificationsPermissions() {
        Log.d("", "Requesting notification permissions")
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

    override fun shouldShowContactsRationalDialog(): Boolean = false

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

    override fun isLocationPermissionAlwaysDenied(): Boolean {
        val status: CLAuthorizationStatus = CLLocationManager.authorizationStatus()
        return status == kCLAuthorizationStatusDenied || status == kCLAuthorizationStatusRestricted
    }

    override fun shouldShowLocationRationalDialog(): Boolean = false

    private val locationManagerDelegate = LocationManagerDelegate()
    private val locationManager = CLLocationManager().apply {
        delegate = locationManagerDelegate
    }

    override fun requestLocationPermission(
        granted: () -> Unit,
        declined: (showRational: Boolean) -> Unit
    ) {
        locationManagerDelegate.grantedCallback = granted
        locationManagerDelegate.declinedCallback = declined
        locationManager.requestWhenInUseAuthorization()
    }

    override fun close() {
        locationManager.delegate = null
    }

    override fun hasAnalyticsPermission(): Boolean {
        return ATTrackingManager.trackingAuthorizationStatus == platform.AppTrackingTransparency.ATTrackingManagerAuthorizationStatusAuthorized
    }

    override fun requestAnalyticsPermission() {
        val url =
            NSURL.URLWithString(UIApplicationOpenSettingsURLString + NSBundle.mainBundle.bundleIdentifier)!!
        Log.d("", url.toString())
        UIApplication.sharedApplication.openURL(
            url,
            NSDictionary.dictionary(),
            null
        )
    }
}

private const val CNAuthorizationStatusLimited: Long = 4

lateinit var requestAppTracking: (callback: (Boolean?) -> Unit) -> Unit
