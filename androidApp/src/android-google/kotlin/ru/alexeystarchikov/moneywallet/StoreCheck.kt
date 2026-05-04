package ru.alexeystarchikov.moneywallet

import android.content.Context
import com.google.android.gms.common.GoogleApiAvailability

class StoreCheck : AppStoreCheck {
    override fun checkCurrentStore(context: Context): Boolean {
        return BuildConfig.FLAVOR.lowercase() == "google"
                && GoogleApiAvailability.getInstance()
            .isGooglePlayServicesAvailable(context) == com.google.android.gms.common.ConnectionResult.SUCCESS
    }
}
