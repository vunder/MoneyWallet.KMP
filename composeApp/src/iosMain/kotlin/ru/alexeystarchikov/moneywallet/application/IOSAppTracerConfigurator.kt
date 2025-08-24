package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator

class IOSAppTracerConfigurator : AppTracerConfigurator {
    override fun init(analyticReports: Boolean, crashReports: Boolean) {
        appCenterAnalyticsEnabled(analyticReports && crashReports)
        appCenterCrashesEnabled(crashReports)

        measureStop()
        measureInit(analyticReports, crashReports)
    }

    override fun stop() {
        appCenterAnalyticsEnabled(false)
        appCenterCrashesEnabled(false)

        measureStop()
    }

    override fun setCrashReportEnabled(value: Boolean) {
        appCenterCrashesEnabled(value)
        if (value)
            measureStart()
        else
            measureStop()
    }

    override fun setAnalyticsEnabled(value: Boolean) {
        appCenterAnalyticsEnabled(value)

        measureStop()
        measureInit(value, true)
        measureStart()
    }
}

lateinit var appCenterAnalyticsEnabled: (value: Boolean) -> Unit
lateinit var appCenterCrashesEnabled: (value: Boolean) -> Unit
lateinit var trackErrorWithAppCenter: (
    exceptionType: String,
    exceptionMessage: String,
    stackTrace: List<String>,
    properties: Map<String, String>,
    attachments: Map<String, String>?
) -> Unit
lateinit var trackThrowableWithAppCenter: (
    throwable: Throwable,
    properties: Map<String, String>,
    attachments: Map<String, String>?
) -> Unit
lateinit var trackEventWithAppCenter: (eventName: String, properties: Map<String, String>) -> Unit

lateinit var measureStart: () -> Unit
lateinit var measureStop: () -> Unit
lateinit var measureInit: (analyticReports: Boolean, crashReports: Boolean) -> Unit
lateinit var trackEventWithMeasure: (name: String, attributes: Map<String, String>) -> Unit
lateinit var trackErrorWithMeasure: (error: Throwable, attributes: Map<String, String>) -> Unit
lateinit var trackScreenWithMeasure: (name: String) -> Unit
