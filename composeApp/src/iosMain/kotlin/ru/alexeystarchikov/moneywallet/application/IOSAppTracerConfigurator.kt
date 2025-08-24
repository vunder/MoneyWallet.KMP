package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator

class IOSAppTracerConfigurator : AppTracerConfigurator {
    override fun init(analyticReports: Boolean, crashReports: Boolean) {
//        measureStop()
//        measureInit(analyticReports, crashReports)
    }

    override fun stop() {
//        measureStop()
    }

    override fun setCrashReportEnabled(value: Boolean) {
//        if (value)
//            measureStart()
//        else
//            measureStop()
    }

    override fun setAnalyticsEnabled(value: Boolean) {
//        measureStop()
//        init(true, value)
//        measureStart()
    }
}

lateinit var measureStop: () -> Unit
lateinit var measureStart: () -> Unit
lateinit var measureInit: (analyticReports: Boolean, crashReports: Boolean) -> Unit
lateinit var trackEventWithMeasure: (name: String, attributes: Map<String, String>) -> Unit
lateinit var trackErrorWithMeasure: (error: Throwable, attributes: Map<String, String>) -> Unit
lateinit var trackScreenWithMeasure: (name: String) -> Unit
