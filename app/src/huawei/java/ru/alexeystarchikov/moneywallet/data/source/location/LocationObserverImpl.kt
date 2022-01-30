package ru.alexeystarchikov.moneywallet.data.source.location

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Looper
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import com.huawei.hms.common.ApiException
import com.huawei.hms.common.ResolvableApiException
import com.huawei.hms.location.*
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.fillOSProperties

class LocationObserverImpl(
    private val activity: Activity,
    checkLastKnowLocation: Boolean = true,
    lifecycle: Lifecycle
) : LocationObserver(activity, checkLastKnowLocation, lifecycle) {
    private val fusedLocationProviderClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    override fun updateFromLastKnowLocation() {
        fusedLocationProviderClient
            .lastLocation
            .addOnSuccessListener { checkForBetterPosition(it, false) }
            .addOnFailureListener {
                when (it) {
                    is ResolvableApiException -> it.startResolutionForResult(activity, 443)
                    is ApiException -> {
                        //getLastKnowLocation requires HMS Core location permissions
                        //ignoring this error logging
                        if (it.statusCode != 10102) {
                            val properties = hashMapOf(
                                "Source" to "HuaweiLocationObserver.fusedLocationProviderClient.getLastLocation_ApiException",
                                "statusCode" to it.statusCode.toString(),
                            ).apply { fillOSProperties(activity) }
                            CrashesHelper.logError(it, properties)
                        }
                    }
                    else -> CrashesHelper.logError(
                        it,
                        "HuaweiLocationObserver.fusedLocationProviderClient.getLastLocation"
                    )
                }
            }
    }

    override fun startLocationTracking() {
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
                    .requestLocationUpdatesEx(
                        locationRequest,
                        locationCallback,
                        Looper.getMainLooper()
                    )
                    .addOnFailureListener {
                        if (it is ResolvableApiException)
                            it.startResolutionForResult(activity, 444)
                        else CrashesHelper.logError(
                            it,
                            "HuaweiLocationObserver.fusedLocationProviderClient.requestLocationUpdates"
                        )
                    }
            }
            .addOnFailureListener {
                when (it) {
                    is ResolvableApiException -> it.startResolutionForResult(activity, 445)
                    else -> CrashesHelper.logError(
                        it,
                        "HuaweiLocationObserver.settingsClient.checkLocationSettings"
                    )
                }
            }
    }

    override fun stopLocationTracking() {
        fusedLocationProviderClient
            .removeLocationUpdates(locationCallback)
            .addOnFailureListener {
                if (it is ResolvableApiException)
                    it.startResolutionForResult(activity, 446)
                else if (it !is ApiException || (it.statusCode != 10104 && it.statusCode != 10804)) //NO_MATCHED_CALLBACK for SDK and Service
                    CrashesHelper.logError(
                        it,
                        "HuaweiLocationObserver.fusedLocationProviderClient.removeLocationUpdates"
                    )
            }
    }

    private val locationCallback: LocationCallback = object : LocationCallback() {
        override fun onLocationResult(locationResult: LocationResult?) {
            //Process the location callback result.
            checkForBetterPosition(locationResult?.lastLocation, true)
        }
    }
}
