package ru.alexeystarchikov.moneywallet.data.source.location

import android.app.Activity
import android.os.Looper
import com.google.android.gms.common.GoogleApiAvailability
import com.huawei.hms.api.HuaweiApiAvailability
import com.huawei.hms.common.ApiException
import com.huawei.hms.common.ResolvableApiException
import com.huawei.hms.location.*
import ru.alexeystarchikov.moneywallet.data.source.availability.EmuiDataSource
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper

class HuaweiLocationObserver(
        private val activity: Activity,
        checkLastKnowLocation: Boolean
) : LocationObserver(activity, checkLastKnowLocation) {
    private val fusedLocationProviderClient: FusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(context)

    override fun updateFromLastKnowLocation() {
        fusedLocationProviderClient
                .lastLocation
                .addOnSuccessListener { checkForBetterPosition(it, false) }
                .addOnFailureListener {
                    when (it) {
                        is ResolvableApiException -> it.startResolutionForResult(activity, 444)
                        is ApiException -> {
                            //getLastKnowLocation requires HMS Core location permissions
                            //ignoring this error logging
                            if (it.statusCode != 10102) {
                                val properties = hashMapOf(
                                        "Source" to "HuaweiLocationObserver.fusedLocationProviderClient.getLastLocation_ApiException",
                                        "statusCode" to it.statusCode.toString(),
                                        "EmuiApiLevel" to EmuiDataSource().getEmuiApiLevel().blockingGet(-1).toString(),
                                        "InstallerPackageName" to (context.packageManager.getInstallerPackageName(context.packageName) ?: ""),
                                        "MANUFACTURER" to android.os.Build.MANUFACTURER,
                                        "isGooglePlayServicesAvailable" to GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(activity).toString(),
                                        "getClientVersion" to GoogleApiAvailability.getInstance().getClientVersion(activity).toString(),
                                        "GOOGLE_PLAY_SERVICES_PACKAGE" to GoogleApiAvailability.GOOGLE_PLAY_SERVICES_PACKAGE,
                                        "GOOGLE_PLAY_STORE_PACKAGE" to GoogleApiAvailability.GOOGLE_PLAY_STORE_PACKAGE,
                                        "GOOGLE_PLAY_SERVICES_VERSION_CODE" to GoogleApiAvailability.GOOGLE_PLAY_SERVICES_VERSION_CODE.toString(),
                                        "isHuaweiMobileServicesAvailable" to HuaweiApiAvailability.getInstance().isHuaweiMobileServicesAvailable(activity).toString()
                                )
                                CrashesHelper.logError(it, properties)
                            }
                        }
                        else -> CrashesHelper.logError(it, "HuaweiLocationObserver.fusedLocationProviderClient.getLastLocation")
                    }
                }
    }

    override fun startLocationTracking() {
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
                .addOnFailureListener {
                    when (it) {
                        is ResolvableApiException -> it.startResolutionForResult(activity, 445)
                        else -> CrashesHelper.logError(it, "HuaweiLocationObserver.settingsClient.checkLocationSettings")
                    }
                }
    }

    override fun stopLocationTracking() {
        fusedLocationProviderClient
                .removeLocationUpdates(locationCallback)
                .addOnFailureListener {
                    if (it !is ApiException || (it.statusCode != 10104 && it.statusCode != 10804)) //NO_MATCHED_CALLBACK for SDK and Service
                        CrashesHelper.logError(it, "HuaweiLocationObserver.fusedLocationProviderClient.removeLocationUpdates")
                }
    }

    private val locationCallback: LocationCallback = object : LocationCallback() {
        override fun onLocationResult(locationResult: LocationResult?) {
            //Process the location callback result.
            checkForBetterPosition(locationResult?.lastLocation, true)
        }
    }
}
