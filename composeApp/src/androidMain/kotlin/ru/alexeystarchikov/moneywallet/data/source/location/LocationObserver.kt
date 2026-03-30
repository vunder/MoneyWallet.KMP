package ru.alexeystarchikov.moneywallet.data.source.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.app.ActivityCompat
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onSubscription
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.models.LocationSourceEnum
import java.util.concurrent.atomic.AtomicBoolean

abstract class LocationObserver(
    protected val context: Context,
    override var checkLastKnowLocation: Boolean,
    protected val crashLogger: CrashLogger
) : ru.alexeystarchikov.moneywallet.domain.LocationObserver {
    private var location: Location? = null
    private var temporaryValue = false
    private val tracking = AtomicBoolean(false)
    private val _locationFlow =
        MutableSharedFlow<ru.alexeystarchikov.moneywallet.domain.Location?>(1)
    private var _subscribers = 0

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

    protected abstract fun updateFromLastKnowLocation()
    protected abstract fun startLocationTracking()
    protected abstract fun stopLocationTracking()

    protected fun checkForBetterPosition(newLocation: Location?, isActual: Boolean) {
        if (newLocation != null && isBetterLocation(newLocation, isActual, location)) {
            if (newLocation.provider?.isEmpty() != false) {
                val sourceType = newLocation.extras?.getInt("SourceType", 0) ?: 0
                if (sourceType > 0)
                    newLocation.provider =
                        if ((sourceType shl 4) == 1) LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER
            }
            this.location = newLocation
            _locationFlow.tryEmit(
                ru.alexeystarchikov.moneywallet.domain.Location(
                    latitude = this.location!!.latitude,
                    longitude = this.location!!.longitude,
                    altitude = if (this.location!!.hasAltitude()) this.location!!.altitude else null,
                    accuracy = this.location!!.accuracy.toDouble(),
                    verticalAccuracyMeters = if (this.location!!.hasVerticalAccuracy()) this.location!!.verticalAccuracyMeters.toDouble() else null,
                    source = when (this.location!!.provider) {
                        LocationManager.GPS_PROVIDER -> LocationSourceEnum.Satellite.toString()
                        LocationManager.NETWORK_PROVIDER -> LocationSourceEnum.Cellular.toString()
                        "fused" -> LocationSourceEnum.Unknown.toString()
                        else -> LocationSourceEnum.Unknown.toString()
                    }
                )
            )
        }
    }

    private fun trackLocation() {
        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
            && ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        )
            return

        if (tracking.getAndSet(true))
            return

        temporaryValue = true
        if (checkLastKnowLocation)
            updateFromLastKnowLocation()
        startLocationTracking()
    }

    private fun unTrackLocation() {
        if (!tracking.getAndSet(false))
            return

        stopLocationTracking()
        _locationFlow.tryEmit(null)
    }

    /**
     * Determines whether one Location reading is better than the current Location fix
     *
     * @param location            The new Location that you want to evaluate
     * @param currentBestLocation The current Location fix, to which you want to compare the new one
     */
    private fun isBetterLocation(
        location: Location?,
        isActual: Boolean,
        currentBestLocation: Location?
    ): Boolean {
        val temp: Boolean = temporaryValue
        temporaryValue = !isActual
        if (location == null) return false
        if (currentBestLocation == null) {
            // A new location is always better than no location
            return true
        }

        //Any actual value always better than "getLastKnownLocation"
        if (temp && isActual) return true

        // Check whether the new location fix is newer or older
        val timeDelta = location.time - currentBestLocation.time
        val isSignificantlyNewer = timeDelta > TWO_MINUTES
        //        boolean isSignificantlyOlder = timeDelta < -TWO_MINUTES;
        val isNewer = timeDelta > 0

        // If it's been more than two minutes since the current location, use the new location
        // because the user has likely moved
        if (isSignificantlyNewer) {
            return true
            /*
            // If the new location is more than two minutes older, it must be worse
        } else if (isSignificantlyOlder) {
            return false;
        */
        }

        // Check whether the new location fix is more or less accurate
        val accuracyDelta = (location.accuracy - currentBestLocation.accuracy).toInt()
        val isLessAccurate = accuracyDelta > 0
        val isMoreAccurate = accuracyDelta < 0
        val isSignificantlyLessAccurate = accuracyDelta > 200

        // Check if the old and new location are from the same provider
        val isFromSameProvider = isSameProvider(
            location.provider,
            currentBestLocation.provider
        )

        // Determine location quality using a combination of timeliness and accuracy
        return if (isMoreAccurate) {
            true
        } else if (isNewer && !isLessAccurate) {
            true
        } else {
            isNewer && !isSignificantlyLessAccurate && isFromSameProvider
        }
    }

    /**
     * Checks whether two providers are the same
     */
    private fun isSameProvider(provider1: String?, provider2: String?): Boolean =
        provider1 == provider2

    companion object {
        private const val TWO_MINUTES = 1000 * 60 * 2
    }
}
