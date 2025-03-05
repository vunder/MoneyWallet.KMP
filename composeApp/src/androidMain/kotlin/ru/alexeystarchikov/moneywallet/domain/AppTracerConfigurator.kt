package ru.alexeystarchikov.moneywallet.domain

import android.content.Context

interface AppTracerConfigurator {
    fun init(context: Context, analyticReports: Boolean, crashReports: Boolean)
    fun stop()
    fun setCrashReportEnabled(value: Boolean)
    fun setAnalyticsEnabled(value: Boolean, context: Context)
}