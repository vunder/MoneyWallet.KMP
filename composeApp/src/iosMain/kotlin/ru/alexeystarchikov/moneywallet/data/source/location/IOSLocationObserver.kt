package ru.alexeystarchikov.moneywallet.data.source.location

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onSubscription
import platform.CoreLocation.CLLocationManager
import ru.alexeystarchikov.moneywallet.domain.Location
import ru.alexeystarchikov.moneywallet.models.LocationSourceEnum
import kotlin.concurrent.atomics.ExperimentalAtomicApi

@OptIn(ExperimentalAtomicApi::class, ExperimentalForeignApi::class)
class IOSLocationObserver : ru.alexeystarchikov.moneywallet.domain.LocationObserver {
    private val locationManager = CLLocationManager()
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

    private fun trackLocation() {
        if (!locationManager.locationServicesEnabled())
            return

        if (tracking.exchange(true))
            return

        temporaryValue = true
        if (checkLastKnowLocation) {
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
            }
        }
        startLocationTracking()
    }

    private fun startLocationTracking() {
        locationManager.startUpdatingLocation()
    }

    private fun unTrackLocation() {
        if (!tracking.exchange(false))
            return

        stopLocationTracking()
        _locationFlow.tryEmit(null)
    }

    private fun stopLocationTracking() {
        locationManager.stopUpdatingLocation()
    }
}