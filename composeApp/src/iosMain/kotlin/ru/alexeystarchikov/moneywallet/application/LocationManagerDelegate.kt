package ru.alexeystarchikov.moneywallet.application

import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted
import platform.darwin.NSObject

internal class LocationManagerDelegate(
    var grantedCallback: (() -> Unit)? = null,
    var declinedCallback: ((showRational: Boolean) -> Unit)? = null
) : NSObject(), CLLocationManagerDelegateProtocol {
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