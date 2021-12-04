package ru.alexeystarchikov.moneywallet.data.source.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.app.ActivityCompat
import androidx.lifecycle.LiveData
import java.util.concurrent.atomic.AtomicBoolean

abstract class LocationObserver(
    protected val context: Context,
    var checkLastKnowLocation: Boolean
) : LiveData<Location>() {
    private var location: Location? = null
    private var temporaryValue = false
    private val TWO_MINUTES = 1000 * 60 * 2
    private var tracking = AtomicBoolean(false)

    override fun onActive() {
        super.onActive()
//        trackLocation()
    }

    override fun onInactive() {
        tracking.set(false)
        stopLocationTracking()
        super.onInactive()
    }

    fun tryStart() {
        if (!hasActiveObservers())
            return
        trackLocation()
    }

    fun tryStop() {
        tracking.set(false)
        stopLocationTracking()
    }

    abstract fun updateFromLastKnowLocation()
    abstract fun startLocationTracking()
    abstract fun stopLocationTracking()

    protected fun checkForBetterPosition(newLocation: Location?, isActual: Boolean) {
        if (newLocation != null && isBetterLocation(newLocation, isActual, location)) {
            this.location = newLocation
            postValue(this.location!!)
        }
    }

    private fun trackLocation() {
        if (tracking.getAndSet(true))
            return

        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
            && ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            // TODO: Consider calling
            //    ActivityCompat#requestPermissions
            // here to request the missing permissions, and then overriding
            //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
            //                                          int[] grantResults)
            // to handle the case where the user grants the permission. See the documentation
            // for ActivityCompat#requestPermissions for more details.
            return
        }
        temporaryValue = true
        if (checkLastKnowLocation)
            updateFromLastKnowLocation()
        startLocationTracking()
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
}
