package ru.alexeystarchikov.moneywallet.domain

interface AppTracerConfigurator {
    fun init(analyticReports: Boolean, crashReports: Boolean)
    fun stop()
    fun setCrashReportEnabled(value: Boolean)
    fun setAnalyticsEnabled(value: Boolean)
}