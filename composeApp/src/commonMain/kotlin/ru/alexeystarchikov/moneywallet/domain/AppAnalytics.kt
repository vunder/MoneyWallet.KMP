package ru.alexeystarchikov.moneywallet.domain

interface AppAnalytics {
    fun trackScreen(name: String, properties: Map<String, String> = emptyMap())
    fun startSpan(name: String): TraceSpan
    fun trackEvent(name: String, properties: Map<String, String> = emptyMap())
}
