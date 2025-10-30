package ru.alexeystarchikov.moneywallet.application

import com.microsoft.appcenter.analytics.Analytics
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import sh.measure.android.Measure
import sh.measure.android.attributes.StringAttr

class AndroidAppAnalytics : AppAnalytics {
    override fun trackScreen(name: String, properties: Map<String, String>) {
        Analytics.trackEvent("navigation", mapOf("screen" to name))
        Measure.trackScreenView(
            screenName = name,
            attributes = properties.map { it.key to StringAttr(it.value) }.toMap()
        )
    }
}