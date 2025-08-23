package ru.alexeystarchikov.moneywallet.application

import com.microsoft.appcenter.analytics.Analytics
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import sh.measure.android.Measure

class AndroidAppAnalytics : AppAnalytics {
    override fun trackScreen(name: String) {
        Analytics.trackEvent("navigation", mapOf("screen" to name))
        Measure.trackScreenView(name)
    }
}