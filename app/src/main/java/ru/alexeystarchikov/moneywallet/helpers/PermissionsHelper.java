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
        if (!preferences.getBoolean("asked_for_internet_permissions", false)) {
            List<String> permissions = new ArrayList<>();
            if (ActivityCompat.checkSelfPermission(
                    activity,
                    Manifest.permission.INTERNET) != PackageManager.PERMISSION_GRANTED)
                permissions.add(Manifest.permission.INTERNET);
            if (permissions.size() > 0) {
                preferences.edit().putBoolean("asked_for_internet_permissions", true).apply();
                ActivityCompat.requestPermissions(activity, permissions.toArray(new String[0]), 0);
            }
        }
    }

}
