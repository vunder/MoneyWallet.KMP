package ru.alexeystarchikov.moneywallet.helpers;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.support.v4.app.ActivityCompat;

/**
 * Created by alexe on 19.11.2017.
 */

public class PermissionsHelper {

    public static void requestPermissions(Activity activity) {
        int fineLocationPermissions = ActivityCompat.checkSelfPermission(
                activity.getApplicationContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
        );
        int coarseLocationPermissions = ActivityCompat.checkSelfPermission(
                activity.getApplicationContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION
        );
        if (fineLocationPermissions != PackageManager.PERMISSION_GRANTED || coarseLocationPermissions != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(activity, new String[] {
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, 0);
        }
    }

}
