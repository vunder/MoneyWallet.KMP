package ru.alexeystarchikov.moneywallet.helpers;

import android.Manifest;

import androidx.core.app.ActivityCompat;
import androidx.lifecycle.LiveData;

import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;

import com.huawei.hms.location.FusedLocationProviderClient;
import com.huawei.hms.location.LocationCallback;
import com.huawei.hms.location.LocationRequest;
import com.huawei.hms.location.LocationResult;
import com.huawei.hms.location.LocationServices;
import com.huawei.hms.location.LocationSettingsRequest;
import com.huawei.hms.location.SettingsClient;

import org.xms.g.utils.GlobalEnvSetting;

public class LocationObserver extends LiveData<Location> {

    private final Context mContext;
    //Google
    private final LocationManager mLocationManager;
    //HMS
    private final FusedLocationProviderClient fusedLocationProviderClient;
    private LocationRequest mLocationRequest;
    //Shared
    private Location mLocation;
    private boolean mTemporaryValue;
    private final boolean checkLastKnowLocation;

    public LocationObserver(Context context) {
        this(context, true);
    }

    public LocationObserver(Context context, boolean checkLastKnowLocation) {
        mContext = context;
        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(context);
        mLocationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        this.checkLastKnowLocation = checkLastKnowLocation;
    }

    @Override
    protected void onActive() {
        super.onActive();

        if (ActivityCompat.checkSelfPermission(mContext, Manifest.permission.ACCESS_FINE_LOCATION) !=
                PackageManager.PERMISSION_GRANTED) {
            // TODO: Consider calling
            //    ActivityCompat#requestPermissions
            // here to request the missing permissions, and then overriding
            //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
            //                                          int[] grantResults)
            // to handle the case where the user grants the permission. See the documentation
            // for ActivityCompat#requestPermissions for more details.
            return;
        }
        mTemporaryValue = true;
        if (checkLastKnowLocation) {
            if (GlobalEnvSetting.isHms()) {
                fusedLocationProviderClient
                        .getLastLocation()
                        .addOnSuccessListener(location -> checkForBetterPosition(location, false))
                        .addOnFailureListener(e -> CrashesHelper.logError(e, "fusedLocationProviderClient.getLastLocation"));
            } else {
                checkForBetterPosition(mLocationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER), false);
                checkForBetterPosition(mLocationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER), false);
            }
        }

        if (GlobalEnvSetting.isHms()) {
            SettingsClient settingsClient = LocationServices.getSettingsClient(mContext);
            LocationSettingsRequest.Builder builder = new LocationSettingsRequest.Builder();
            mLocationRequest = new LocationRequest();
            mLocationRequest.setInterval(1000);
            mLocationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);
            builder.addLocationRequest(mLocationRequest);
            LocationSettingsRequest locationSettingsRequest = builder.build();

            //check Location Settings
            settingsClient.checkLocationSettings(locationSettingsRequest)
                    .addOnSuccessListener(locationSettingsResponse -> {
                        //Have permissions， send requests
                        fusedLocationProviderClient
                                .requestLocationUpdates(mLocationRequest, mLocationCallback, Looper.getMainLooper())
                                .addOnFailureListener(e -> CrashesHelper.logError(e, "fusedLocationProviderClient.requestLocationUpdates"));
                    })
                    .addOnFailureListener(e -> CrashesHelper.logError(e, "settingsClient.checkLocationSettings"));
        } else {
            try {
                mLocationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, mLocationListener);
            } catch (IllegalArgumentException e) {
                if (e.getMessage() == null || !e.getMessage().contains("provider doesn't exist"))
                    throw e;
            }
            try {
                mLocationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, mLocationListener);
            } catch (IllegalArgumentException e) {
                if (e.getMessage() == null || !e.getMessage().contains("provider doesn't exist"))
                    throw e;
            }
        }
    }

    @Override
    protected void onInactive() {
        if (GlobalEnvSetting.isHms()) {
            fusedLocationProviderClient
                    .removeLocationUpdates(mLocationCallback)
                    .addOnFailureListener(e -> CrashesHelper.logError(e, "fusedLocationProviderClient.removeLocationUpdates"));
        } else {
            if (mLocationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ||
                    mLocationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                mLocationManager.removeUpdates(mLocationListener);
            }
        }

        super.onInactive();
    }

    private final LocationListener mLocationListener = new LocationListener() {
        @Override
        public void onLocationChanged(Location location) {
            checkForBetterPosition(location, true);
        }

        @Override
        public void onStatusChanged(String s, int i, Bundle bundle) {

        }

        @Override
        public void onProviderEnabled(String s) {

        }

        @Override
        public void onProviderDisabled(String s) {

        }
    };

    private final LocationCallback mLocationCallback = new LocationCallback() {
        @Override
        public void onLocationResult(LocationResult locationResult) {
            if (locationResult != null) {
                //Process the location callback result.
                checkForBetterPosition(locationResult.getLastLocation(), true);
            }
        }
    };

    private static final int TWO_MINUTES = 1000 * 60 * 2;

    /**
     * Determines whether one Location reading is better than the current Location fix
     *
     * @param location            The new Location that you want to evaluate
     * @param currentBestLocation The current Location fix, to which you want to compare the new one
     */
    private boolean isBetterLocation(Location location, boolean isActual, Location currentBestLocation) {
        boolean temp = mTemporaryValue;
        mTemporaryValue = !isActual;
        if (location == null)
            return false;
        if (currentBestLocation == null) {
            // A new location is always better than no location
            return true;
        }

        //Any actual value always better than "getLastKnownLocation"
        if (temp && isActual)
            return true;

        // Check whether the new location fix is newer or older
        long timeDelta = location.getTime() - currentBestLocation.getTime();
        boolean isSignificantlyNewer = timeDelta > TWO_MINUTES;
//        boolean isSignificantlyOlder = timeDelta < -TWO_MINUTES;
        boolean isNewer = timeDelta > 0;

        // If it's been more than two minutes since the current location, use the new location
        // because the user has likely moved
        if (isSignificantlyNewer) {
            return true;
        /*
            // If the new location is more than two minutes older, it must be worse
        } else if (isSignificantlyOlder) {
            return false;
        */
        }

        // Check whether the new location fix is more or less accurate
        int accuracyDelta = (int) (location.getAccuracy() - currentBestLocation.getAccuracy());
        boolean isLessAccurate = accuracyDelta > 0;
        boolean isMoreAccurate = accuracyDelta < 0;
        boolean isSignificantlyLessAccurate = accuracyDelta > 200;

        // Check if the old and new location are from the same provider
        boolean isFromSameProvider = isSameProvider(location.getProvider(),
                currentBestLocation.getProvider());

        // Determine location quality using a combination of timeliness and accuracy
        if (isMoreAccurate) {
            return true;
        } else if (isNewer && !isLessAccurate) {
            return true;
        } else {
            return isNewer && !isSignificantlyLessAccurate && isFromSameProvider;
        }
    }

    /**
     * Checks whether two providers are the same
     */
    private boolean isSameProvider(String provider1, String provider2) {
        if (provider1 == null) {
            return provider2 == null;
        }
        return provider1.equals(provider2);
    }

    private void checkForBetterPosition(Location location, boolean isActual) {
        if (isBetterLocation(location, isActual, mLocation)) {
            mLocation = location;
            postValue(mLocation);
        }
    }
}
