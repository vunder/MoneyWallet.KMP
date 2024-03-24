package ru.alexeystarchikov.moneywallet.application

import com.microsoft.appcenter.analytics.Analytics

class AppTracerImpl : AppTracer {
    override fun event(name: String) {
        Analytics.trackEvent(name)
    }

    override fun event(name: String, properties: Map<String, String>) {
        Analytics.trackEvent(name, properties)
    }
}
