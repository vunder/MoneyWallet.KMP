package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator

class IOSAppTracerConfigurator : AppTracerConfigurator {
    override fun init(analyticReports: Boolean, crashReports: Boolean) {
        AppTracker.measureStop()
        AppTracker.measureInit(analyticReports, crashReports)
    }

    override fun stop() {
        AppTracker.measureStop()
    }

    override fun setCrashReportEnabled(value: Boolean) {
        if (value)
            AppTracker.measureStart()
        else
            AppTracker.measureStop()
    }

    override fun setAnalyticsEnabled(value: Boolean) {
        AppTracker.measureStop()
        AppTracker.measureInit(value, true)
        AppTracker.measureStart()
    }
}

lateinit var requestAppTracking: (callback: (Boolean) -> Unit) -> Unit
