package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.AppAnalytics

class IOSAppAnalytics : AppAnalytics {
    override fun trackScreen(name: String) {
        trackEventWithAppCenter("navigation", mapOf("screen" to name))
        trackScreenWithMeasure(name)
    }
}