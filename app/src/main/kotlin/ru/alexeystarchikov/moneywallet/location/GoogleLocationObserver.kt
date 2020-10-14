package ru.alexeystarchikov.moneywallet.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle

class GoogleLocationObserver(
        private val context: Context,
        private val checkLastKnowLocation: Boolean = true
) : LocationObserver(context, checkLastKnowLocation) {
    private var locationManager: LocationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    @SuppressLint("MissingPermission")
    override fun onActive() {
        super.onActive()

        if (checkLastKnowLocation) {
            checkForBetterPosition(locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER), false);
            checkForBetterPosition(locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER), false);
        }
        try {
            locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0f, locationListener);
        } catch (e: IllegalArgumentException) {
            if (e.message == null || !e.message!!.contains("provider doesn't exist"))
                throw e
        }
        try {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0f, locationListener);
        } catch (e: IllegalArgumentException) {
            if (e.message == null || !e.message!!.contains("provider doesn't exist"))
                throw e
        }
    }

    override fun onInactive() {
        if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ||
                locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            locationManager.removeUpdates(locationListener);
        }

        super.onInactive()
    }

    private val locationListener: LocationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            checkForBetterPosition(location, true)
        }

        override fun onStatusChanged(s: String, i: Int, bundle: Bundle) {}
        override fun onProviderEnabled(s: String) {}
        override fun onProviderDisabled(s: String) {}
    }
}
