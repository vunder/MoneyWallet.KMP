package ru.alexeystarchikov.moneywallet.application

interface AppTracerConfigurator {
    fun setCrashReportEnabled(value: Boolean)
    fun autoSendCrashReports(value: Boolean)
    fun setAnalyticsEnabled(value: Boolean)
}
