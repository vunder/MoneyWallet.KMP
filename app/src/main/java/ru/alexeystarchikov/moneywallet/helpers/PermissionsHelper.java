package ru.alexeystarchikov.moneywallet.helpers;

import android.Manifest;
import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.preference.PreferenceManager;

import java.util.ArrayList;
import java.util.List;

import androidx.core.app.ActivityCompat;

public class PermissionsHelper {

    public static void requestPermissions(Activity activity) {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(activity);
        boolean hasInternetPermission = ActivityCompat.checkSelfPermission(
                activity,
                Manifest.permission.INTERNET) == PackageManager.PERMISSION_GRANTED;
        if (!hasInternetPermission && !preferences.getBoolean("asked_for_internet_permissions", false)) {
            preferences.edit().putBoolean("asked_for_internet_permissions", true).apply();
            ActivityCompat.requestPermissions(activity, new String[]{Manifest.permission.INTERNET}, 0);
        }
    }

}
