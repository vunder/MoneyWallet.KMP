package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator

class IOSAppTracerConfigurator : AppTracerConfigurator {
    private var initialized = false
    private var _analyticReports: Boolean = false
    private var _crashReports: Boolean = false

    override fun init(analyticReports: Boolean, crashReports: Boolean) {
        if (initialized && analyticReports == _analyticReports && crashReports == _crashReports)
            return
        initialized = true
        _analyticReports = analyticReports
        _crashReports = crashReports
        AppTracker.measureInit(analyticReports, crashReports)
    }

    override fun stop() {
        AppTracker.measureStop()
    }

    override fun setCrashReportEnabled(value: Boolean) {
        AppTracker.measureStop()
        AppTracker.measureInit(_analyticReports, value)
        AppTracker.measureStart()
    }

    override fun setAnalyticsEnabled(value: Boolean) {
        AppTracker.measureStop()
        AppTracker.measureInit(value, _crashReports)
        AppTracker.measureStart()
    }
}
