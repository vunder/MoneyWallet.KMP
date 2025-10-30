package ru.alexeystarchikov.moneywallet.domain

interface AppAnalytics {
    fun trackScreen(name: String, properties: Map<String, String> = emptyMap())
}