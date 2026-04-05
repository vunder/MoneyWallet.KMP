package ru.alexeystarchikov.moneywallet.locationikit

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
import platform.darwin.dispatch_get_main_queue
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.domain.Location
import ru.alexeystarchikov.moneywallet.domain.LocationObserver
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi

@OptIn(ExperimentalAtomicApi::class, ExperimentalForeignApi::class)
internal class IOSLocationObserver : LocationObserver {
    private val locationManager = CLLocationManager().apply {
        desiredAccuracy = kCLLocationAccuracyBestForNavigation
        pausesLocationUpdatesAutomatically = false
        distanceFilter = kCLDistanceFilterNone
    }
    private var temporaryValue = false
    private val tracking = AtomicBoolean(false)
    private val _locationFlow = MutableSharedFlow<Location?>(1)
    private var _subscribers = 0
    private var _checkLastKnowLocation = false
    private var locationUpdater: CLLocationUpdater? = null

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
                        source = "Satellite"//LocationSourceEnum.Satellite.toString()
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
//        locationManager.delegate = LocationDelegate(_locationFlow)
//        locationManager.startUpdatingLocation()
        locationUpdater =
            CLLocationUpdater.liveUpdaterWithQueue(dispatch_get_main_queue()) { locationUpdate ->
                Log.d("IOSLocationObserver", "CLLocationUpdater.liveUpdaterWithQueue")
                locationUpdate?.location?.let { location ->
                    location.coordinate.useContents {
                        _locationFlow.tryEmit(
                            Location(
                                latitude = this.latitude,
                                longitude = this.longitude,
                                altitude = location.altitude,
                                accuracy = location.horizontalAccuracy,
                                verticalAccuracyMeters = location.verticalAccuracy,
                                source = "Satellite"//LocationSourceEnum.Satellite.toString(),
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
        locationUpdater?.resume()
        Log.d("IOSLocationObserver", "startLocationTracking started $locationUpdater")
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
        locationUpdater?.invalidate()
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
                            source = "Satellite"//LocationSourceEnum.Satellite.toString(),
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

        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
            Log.d(
                "IOSLocationObserver",
                "CLLocationManagerDelegateProtocol didFailWithError $didFailWithError"
            )
        }

        override fun locationManager(
            manager: CLLocationManager,
            didFinishDeferredUpdatesWithError: NSError?
        ) {
            Log.d(
                "IOSLocationObserver",
                "CLLocationManagerDelegateProtocol didFinishDeferredUpdatesWithError $didFinishDeferredUpdatesWithError"
            )
        }
    }
}
