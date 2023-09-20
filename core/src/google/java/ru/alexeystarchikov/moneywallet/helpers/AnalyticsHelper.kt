package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import com.google.android.gms.common.GoogleApiAvailability
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.ktx.Firebase
import com.google.firebase.ktx.app
import com.google.firebase.ktx.options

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
            Firebase.app.setDataCollectionDefaultEnabled(analyticsEnabled)
        }
    }
}
