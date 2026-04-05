package ru.alexeystarchikov.moneywallet.locationkit_huawei

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Looper
import androidx.core.app.ActivityCompat
import com.huawei.hms.api.HuaweiApiAvailability
import com.huawei.hms.common.ApiException
import com.huawei.hms.location.FusedLocationProviderClient
import com.huawei.hms.location.LocationCallback
import com.huawei.hms.location.LocationRequest
import com.huawei.hms.location.LocationResult
import com.huawei.hms.location.LocationServices
import com.huawei.hms.location.LocationSettingsRequest
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.locationikit.LocationObserver

class LocationObserverImpl(
    context: Context,
    checkLastKnowLocation: Boolean = true,
    crashLogger: CrashLogger
) : LocationObserver(context, checkLastKnowLocation, crashLogger) {
    private val fusedLocationProviderClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    override fun updateFromLastKnowLocation() {
        fusedLocationProviderClient
            .lastLocation
            .addOnSuccessListener { checkForBetterPosition(it, false) }
            .addOnFailureListener {
                when (it) {
                    is ApiException -> {
                        //getLastKnowLocation requires HMS Core location permissions
                        //ignoring this error logging
                        if (it.statusCode != 10102) {
                            val properties = hashMapOf(
                                "Source" to "HuaweiLocationObserver.fusedLocationProviderClient.getLastLocation_ApiException",
                                "statusCode" to it.statusCode.toString(),
                            ).apply { fillOSProperties(context) }
                            crashLogger.logError(it, properties)
                        }
                    }

                    else -> crashLogger.logError(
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
                        crashLogger.logError(
                            it,
                            "HuaweiLocationObserver.fusedLocationProviderClient.requestLocationUpdates"
                        )
                    }
            }
            .addOnFailureListener {
                crashLogger.logError(
                    it,
                    "HuaweiLocationObserver.settingsClient.checkLocationSettings"
                )
            }
    }

    override fun stopLocationTracking() {
        fusedLocationProviderClient
            .removeLocationUpdates(locationCallback)
            .addOnFailureListener {
                if (it !is ApiException || (it.statusCode != 10104 && it.statusCode != 10804)) //NO_MATCHED_CALLBACK for SDK and Service
                    crashLogger.logError(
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

    private val EMUI_API = "ro.build.hw_emui_api_level"
    private val UNKNOWN_API_LEVEL = -1

    @SuppressLint("PrivateApi")
    internal fun MutableMap<String, String>.fillOSProperties(context: Context) {
        this["StoreFlavor"] = "huawei"

        val clazz = Class.forName("android.os.SystemProperties")
        val get = clazz.getMethod("getInt", String::class.java, Int::class.java)
        val currentApiLevel = get.invoke(clazz, EMUI_API, UNKNOWN_API_LEVEL) as Int
        this["EmuiApiLevel"] = currentApiLevel.toString()

        val source = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
            context.packageManager.getInstallSourceInfo(context.packageName).initiatingPackageName
        else
            context.packageManager.getInstallerPackageName(context.packageName)
        this["InstallerPackageName"] = source ?: ""

        this["isHuaweiMobileServicesAvailable"] =
            HuaweiApiAvailability.getInstance().isHuaweiMobileServicesAvailable(context).toString()
    }
}
