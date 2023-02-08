package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context

object AnalyticsHelper {
    fun configureAnalytics(
        context: Context,
        analyticsEnabled: Boolean,
        crashReportsEnabled: Boolean
    ) {
        Firebase.analytics.setAnalyticsCollectionEnabled(analyticsEnabled)
    }
}
