package ru.alexeystarchikov.moneywallet.application

import io.ktor.client.HttpClient
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.measure.MeasureSdk

class JVMAppTracerConfigurator(
    httpClient: HttpClient
) : AppTracerConfigurator {
    override fun init(analyticReports: Boolean, crashReports: Boolean) {
        MeasureSdk.setCrashes(crashReports)
        MeasureSdk.setAnalytics(analyticReports)
    }

    override fun stop() {
        MeasureSdk.setAnalytics(false)
        MeasureSdk.setCrashes(false)
    }

    override fun setCrashReportEnabled(value: Boolean) {
        MeasureSdk.setCrashes(value)
    }

    override fun setAnalyticsEnabled(value: Boolean) {
        MeasureSdk.setAnalytics(value)
    }

    init {
        MeasureSdk.setHttpClient(httpClient)
    }
}
