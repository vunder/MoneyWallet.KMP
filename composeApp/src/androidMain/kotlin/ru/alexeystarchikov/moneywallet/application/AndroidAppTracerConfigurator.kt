package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import sh.measure.android.BuildConfig
import sh.measure.android.Measure
import sh.measure.android.config.MeasureConfig
import sh.measure.android.config.ScreenshotMaskLevel

class AndroidAppTracerConfigurator(private val context: Context) : AppTracerConfigurator {
    override fun init(analyticReports: Boolean, crashReports: Boolean) {
        Measure.stop()
        Measure.init(
            context,
            MeasureConfig(
                enableLogging = false,
                trackScreenshotOnCrash = true,
                screenshotMaskLevel = if (BuildConfig.DEBUG) {
                    ScreenshotMaskLevel.SensitiveFieldsOnly
                } else {
                    ScreenshotMaskLevel.AllTextAndMedia
                },
                trackHttpHeaders = true,
                trackHttpBody = true,
                trackActivityIntentData = true,
                //            httpUrlBlocklist = listOf("http://localhost:8080"),
                //            httpUrlAllowlist = listOf("http://example.com"),
                //            httpHeadersBlocklist = listOf("X-USER-EMAIL"),

                samplingRateForErrorFreeSessions = if (analyticReports) 1f else 0f,
                autoStart = crashReports
            )
        )
    }

    override fun stop() {
        Measure.stop()
    }

    override fun setCrashReportEnabled(value: Boolean) {
        if (value)
            Measure.start()
        else
            Measure.stop()
    }

    override fun setAnalyticsEnabled(value: Boolean) {
        Measure.stop()
        init(value, true)
        Measure.start()
    }
}