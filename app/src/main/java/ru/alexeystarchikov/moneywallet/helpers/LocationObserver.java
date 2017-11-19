package ru.alexeystarchikov.moneywallet.helpers;

import android.Manifest;
import android.arch.lifecycle.Lifecycle;
import android.arch.lifecycle.LiveData;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.support.v4.app.ActivityCompat;

/**
 * Created by alexe on 19.11.2017.
 */

public class LocationObserver extends LiveData<Location> implements LocationListener {

    private Context mContext;
    private Lifecycle mLifecycle;
    private LocationManager mLocationManager;
    private static LocationObserver mInstance;

    public static LocationObserver getInstance(Context context, Lifecycle lifecycle) {
        if (mInstance == null) {
            mInstance = new LocationObserver(context, lifecycle);
        }
        return mInstance;
    }

    private LocationObserver(Context context, Lifecycle lifecycle) {
        mContext = context;
        mLifecycle = lifecycle;
        mLocationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
    }

    @Override
    protected void onActive() {
        super.onActive();

        if (ActivityCompat.checkSelfPermission(mContext, Manifest.permission.ACCESS_FINE_LOCATION) !=
                PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(mContext, Manifest.permission.ACCESS_COARSE_LOCATION) !=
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
        mLocationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, this);
        postValue(mLocationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER));
    }

    @Override
    protected void onInactive() {
        mLocationManager.removeUpdates(this);
        super.onInactive();
    }

    @Override
    public void onLocationChanged(Location location) {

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

}
