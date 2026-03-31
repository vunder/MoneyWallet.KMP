package ru.alexeystarchikov.moneywallet.data.source.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import androidx.core.app.ActivityCompat
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.locationikit.LocationObserver

class LocationObserverLocationManager(
    context: Context,
    checkLastKnowLocation: Boolean = true,
    crashLogger: CrashLogger
) : LocationObserver(context, checkLastKnowLocation, crashLogger) {
    private val locationManager: LocationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val hasGps = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
    private val hasNetwork = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

    @SuppressLint("MissingPermission")
    override fun updateFromLastKnowLocation() {
        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
            checkForBetterPosition(
                locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER),
                false
            )
        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
            checkForBetterPosition(
                locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER),
                false
            )
    }

    @SuppressLint("MissingPermission")
    override fun startLocationTracking() {
        if (hasGps)
            try {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    1000,
                    0f,
                    networkLocationListener
                )
            } catch (e: IllegalArgumentException) {
                if (e.message == null || !e.message!!.contains("provider doesn't exist"))
                    crashLogger.logError(e, "startLocationTracking.NETWORK_PROVIDER")
            }

        if (hasNetwork)
            try {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1000,
                    0f,
                    gpsLocationListener
                )
            } catch (e: IllegalArgumentException) {
                if (e.message == null || !e.message!!.contains("provider doesn't exist"))
                    crashLogger.logError(e, "startLocationTracking.GPS_PROVIDER")
            }
    }

    override fun stopLocationTracking() {
//        if (hasGps)
        try {
            locationManager.removeUpdates(gpsLocationListener)
        } catch (e: Exception) {

        }
//        if (hasNetwork)
        try {
            locationManager.removeUpdates(networkLocationListener)
        } catch (e: Exception) {

        }
    }

    private val networkLocationListener: LocationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            checkForBetterPosition(location, true)
        }
    }

    private val gpsLocationListener: LocationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            checkForBetterPosition(location, true)
        }
    }
}
