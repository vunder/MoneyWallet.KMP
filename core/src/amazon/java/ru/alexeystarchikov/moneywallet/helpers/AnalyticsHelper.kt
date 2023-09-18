package ru.alexeystarchikov.moneywallet.core.helpers

import android.content.Context
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.ktx.Firebase

object AnalyticsHelper {
    fun configureAnalytics(
        context: Context,
        analyticsEnabled: Boolean,
        crashReportsEnabled: Boolean
    ) {
        Firebase.analytics.setAnalyticsCollectionEnabled(analyticsEnabled)
    }
}
