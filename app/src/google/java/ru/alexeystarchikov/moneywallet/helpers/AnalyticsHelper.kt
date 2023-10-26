package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.os.Build
import androidx.core.os.bundleOf
import com.google.android.gms.common.GoogleApiAvailability
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.ktx.Firebase

object AnalyticsHelper {
    fun configureAnalytics(
        context: Context,
        analyticsEnabled: Boolean,
        crashReportsEnabled: Boolean
    ) {
        if (GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(context) == com.google.android.gms.common.ConnectionResult.SUCCESS
        ) {
            Firebase.analytics.setAnalyticsCollectionEnabled(analyticsEnabled)
            if (analyticsEnabled) {
                val parameters = bundleOf(
                    "StoreFlavor" to ru.alexeystarchikov.moneywallet.BuildConfig.FLAVOR,
                    "Device" to "${Build.MANUFACTURER} ${Build.MODEL}"
                )
                Firebase.analytics.setDefaultEventParameters(parameters)
            }
        }
    }
}
