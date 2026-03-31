package ru.alexeystarchikov.moneywallet.data.source.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Looper
import com.google.android.gms.location.*
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.locationikit.LocationObserver

class LocationObserverImpl(
    context: Context,
    checkLastKnowLocation: Boolean = true,
    crashLogger: CrashLogger
) : LocationObserver(context, checkLastKnowLocation, crashLogger) {
    private val locationProvider = LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    override fun updateFromLastKnowLocation() {
        locationProvider.lastLocation.addOnSuccessListener { location: Location? ->
            checkForBetterPosition(location, false)
        }
    }

    @SuppressLint("MissingPermission")
    override fun startLocationTracking() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000).build()
        locationProvider.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
    }

    override fun stopLocationTracking() {
        locationProvider.removeLocationUpdates(locationCallback)
    }

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(p0: LocationResult) {
            p0.locations.forEach { checkForBetterPosition(it, true) }
        }
    }
}
