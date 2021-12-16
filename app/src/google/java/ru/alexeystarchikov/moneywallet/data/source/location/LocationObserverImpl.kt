package ru.alexeystarchikov.moneywallet.data.source.location

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import androidx.lifecycle.Lifecycle
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices

class LocationObserverImpl(
    context: Context,
    checkLastKnowLocation: Boolean = true,
    lifecycle: Lifecycle
) : LocationObserver(context, checkLastKnowLocation, lifecycle) {
    private val locationProvider = LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    override fun updateFromLastKnowLocation() {
        locationProvider.lastLocation.addOnSuccessListener {
            checkForBetterPosition(it, false)
        }
    }

    @SuppressLint("MissingPermission")
    override fun startLocationTracking() {
        val locationRequest = LocationRequest.create()
                .setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY)
                .setInterval(1000)
                .setFastestInterval(1000)
        locationProvider.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
//        if (checkLastKnowLocation) {
//            locationProvider.lastLocation.addOnSuccessListener {
//                checkForBetterPosition(it, false)
//            }
//        }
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
