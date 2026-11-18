package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.TraceSpan

internal class IOSAppAnalytics : AppAnalytics {
    override fun trackScreen(name: String, properties: Map<String, String>) =
        AppTracker.trackScreenWithMeasure(name, properties)

    override fun startSpan(name: String): TraceSpan =
        AppTracker.createSpan(name)

    override fun trackEvent(name: String, properties: Map<String, String>) =
        AppTracker.trackEventWithMeasure(name, properties)
}
