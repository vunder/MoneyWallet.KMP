package ru.alexeystarchikov.moneywallet.location

import android.content.Context
import android.os.Looper
import com.huawei.hms.location.*
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper

class HuaweiLocationObserver(
        private val context: Context,
        private val checkLastKnowLocation: Boolean = true
) : LocationObserver(context, checkLastKnowLocation) {
    private val fusedLocationProviderClient: FusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(context)

    override fun onActive() {
        super.onActive()

        if (checkLastKnowLocation) {
            fusedLocationProviderClient
                    .lastLocation
                    .addOnSuccessListener { checkForBetterPosition(it, false) }
                    .addOnFailureListener { CrashesHelper.logError(it, "HuaweiLocationObserver.fusedLocationProviderClient.getLastLocation") }
        }
        val settingsClient = LocationServices.getSettingsClient(context)
        val locationRequest = LocationRequest().apply {
            interval = 1000
            priority = LocationRequest.PRIORITY_HIGH_ACCURACY
        }
        val locationSettingsRequest = LocationSettingsRequest.Builder().apply {
            addLocationRequest(locationRequest)
        }.build()

        //check Location Settings
        settingsClient.checkLocationSettings(locationSettingsRequest)
                .addOnSuccessListener {
                    //Have permissions， send requests
                    fusedLocationProviderClient
                            .requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
                            .addOnFailureListener { CrashesHelper.logError(it, "HuaweiLocationObserver.fusedLocationProviderClient.requestLocationUpdates") }
                }
                .addOnFailureListener { CrashesHelper.logError(it, "HuaweiLocationObserver.settingsClient.checkLocationSettings") }
    }

    override fun onInactive() {
        fusedLocationProviderClient
                .removeLocationUpdates(locationCallback)
                .addOnFailureListener { CrashesHelper.logError(it, "HuaweiLocationObserver.fusedLocationProviderClient.removeLocationUpdates") }

        super.onInactive()
    }

    private val locationCallback: LocationCallback = object : LocationCallback() {
        override fun onLocationResult(locationResult: LocationResult?) {
            //Process the location callback result.
            checkForBetterPosition(locationResult?.lastLocation, true)
        }
    }
}
