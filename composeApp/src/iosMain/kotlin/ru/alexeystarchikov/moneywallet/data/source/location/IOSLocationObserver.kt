package ru.alexeystarchikov.moneywallet.data.source.location

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onSubscription
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.CLLocationUpdater
import platform.CoreLocation.kCLDistanceFilterNone
import platform.CoreLocation.kCLLocationAccuracyBestForNavigation
import platform.Foundation.NSError
import platform.darwin.NSObject
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.domain.Location
import ru.alexeystarchikov.moneywallet.models.LocationSourceEnum
import kotlin.concurrent.atomics.ExperimentalAtomicApi

@OptIn(ExperimentalAtomicApi::class, ExperimentalForeignApi::class)
class IOSLocationObserver : ru.alexeystarchikov.moneywallet.domain.LocationObserver {
    private val locationManager = CLLocationManager().apply {
        desiredAccuracy = kCLLocationAccuracyBestForNavigation
        pausesLocationUpdatesAutomatically = false
        distanceFilter = kCLDistanceFilterNone
    }
    private var temporaryValue = false
    private val tracking = kotlin.concurrent.atomics.AtomicBoolean(false)
    private val _locationFlow = MutableSharedFlow<Location?>(1)
    private var _subscribers = 0
    private var _checkLastKnowLocation = false

    override var checkLastKnowLocation: Boolean
        get() = _checkLastKnowLocation
        set(value) {
            _checkLastKnowLocation = value
        }


    override val locations = _locationFlow
//        .asSharedFlow()
        .onSubscription {
            if (_subscribers == 0) {
                trackLocation()
            }
            ++_subscribers
        }
        .onCompletion {
            --_subscribers
            if (_subscribers == 0) {
                unTrackLocation()
            }
        }
        .onEach { Log.d("IOSLocationObserver", "location onEach $it") }

    private fun trackLocation() {
        if (!locationManager.locationServicesEnabled()) {
            Log.d("IOSLocationObserver", "iOS location services NOT enabled")
            return
        }

        if (tracking.exchange(true))
            return

        temporaryValue = true
        if (checkLastKnowLocation) {
            Log.d("IOSLocationObserver", "trackLocation getting last known location")
            locationManager.location?.let {
                _locationFlow.tryEmit(
                    Location(
                        latitude = it.coordinate.useContents { latitude },
                        longitude = it.coordinate.useContents { longitude },
                        altitude = it.altitude,
                        accuracy = it.courseAccuracy,
                        verticalAccuracyMeters = it.verticalAccuracy,
                        source = LocationSourceEnum.Satellite.toString()
                    )
                )
            } ?: run {
                _locationFlow.tryEmit(null)
            }
        }
        startLocationTracking()
    }

    private fun startLocationTracking() {
        Log.d("IOSLocationObserver", "startLocationTracking")
        locationManager.delegate = LocationDelegate(_locationFlow)
        locationManager.startUpdatingLocation()
        Log.d("IOSLocationObserver", "startLocationTracking started")
    }

    private fun unTrackLocation() {
        if (!tracking.exchange(false))
            return

        stopLocationTracking()
        _locationFlow.tryEmit(null)
    }

    private fun stopLocationTracking() {
        Log.d("IOSLocationObserver", "stopLocationTracking")
        locationManager.delegate = null
        locationManager.stopUpdatingLocation()
    }

    internal class LocationDelegate(
        private val locationFlow: MutableSharedFlow<Location?>
    ) : NSObject(), CLLocationManagerDelegateProtocol {
        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
            Log.d("IOSLocationObserver", "CLLocationManagerDelegateProtocol didUpdateLocations")
            (didUpdateLocations.lastOrNull() as? CLLocation?)?.let { location ->
                location.coordinate.useContents {
                    locationFlow.tryEmit(
                        Location(
                            latitude = this.latitude,
                            longitude = this.longitude,
                            altitude = location.altitude,
                            accuracy = location.horizontalAccuracy,
                            verticalAccuracyMeters = location.verticalAccuracy,
                            source = LocationSourceEnum.Satellite.toString(),
//                    source = when (this.location!!.provider) {
//                        LocationManager.GPS_PROVIDER -> LocationSourceEnum.Satellite.toString()
//                        LocationManager.NETWORK_PROVIDER -> LocationSourceEnum.Cellular.toString()
//                        "fused" -> LocationSourceEnum.Unknown.toString()
//                        else -> LocationSourceEnum.Unknown.toString()
//                    }
                        )
                    )
                }
            }
        }
    }
}
