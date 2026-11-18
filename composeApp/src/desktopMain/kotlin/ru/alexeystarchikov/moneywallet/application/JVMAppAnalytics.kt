package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.TraceSpan
import ru.alexeystarchikov.moneywallet.measure.MeasureSdk

class JVMAppAnalytics : AppAnalytics {
    override fun trackScreen(name: String, properties: Map<String, String>) =
        MeasureSdk.sendScreenView(name, properties)

    override fun startSpan(name: String): TraceSpan =
        MeasureSdk.startSpan(name)

    override fun trackEvent(name: String, properties: Map<String, String>) =
        MeasureSdk.trackEvent(name, properties)
}
