package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import com.microsoft.appcenter.AppCenter
import com.microsoft.appcenter.crashes.Crashes
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import sh.measure.android.Measure
import sh.measure.android.config.MeasureConfig
import sh.measure.android.config.ScreenshotMaskLevel

class AndroidAppTracerConfigurator(private val context: Context) : AppTracerConfigurator {
    override fun init(analyticReports: Boolean, crashReports: Boolean) {
        AppCenter.setEnabled(analyticReports && crashReports)
        Crashes.setEnabled(crashReports)

        Measure.init(
            context,
            MeasureConfig(
                enableLogging = false,
                trackScreenshotOnCrash = true,
                screenshotMaskLevel = ScreenshotMaskLevel.SensitiveFieldsOnly,
                trackHttpHeaders = true,
                trackHttpBody = true,
                trackActivityIntentData = true,
                //            httpUrlBlocklist = listOf("http://localhost:8080"),
                //            httpUrlAllowlist = listOf("http://example.com"),
                //            httpHeadersBlocklist = listOf("X-USER-EMAIL"),

                samplingRateForErrorFreeSessions = if (analyticReports) 1f else 0f,
                traceSamplingRate = if (analyticReports) 1f else 0f,
                coldLaunchSamplingRate = if (analyticReports) 1f else 0f,
                warmLaunchSamplingRate = if (analyticReports) 1f else 0f,
                hotLaunchSamplingRate = if (analyticReports) 1f else 0f,
                journeySamplingRate = if (analyticReports) 1f else 0f,
                autoStart = crashReports
            )
        )
//        if (crashReports) {
////            Measure.setShakeListener(object : MsrShakeListener {
////                override fun onShake() {
////                    val attributes = AttributesBuilder().apply {
////                        mutableMapOf<String, String>()
////                            .apply { this.fillDeviceProperties() }
////                            .filter { it.value.isNotBlank() }
////                            .forEach { this.put(it.key, it.value) }
////                    }.build()
////                    Measure.launchBugReportActivity(takeScreenshot = true, attributes = attributes)
////                }
////            })
//        } else {
//            Measure.setShakeListener(null)
//        }
    }

    override fun stop() {
        AppCenter.setEnabled(false)
        Crashes.setEnabled(false)

        Measure.stop()
    }

    override fun setCrashReportEnabled(value: Boolean) {
        Crashes.setEnabled(value)
        if (value)
            Measure.start()
        else
            Measure.stop()
    }

    override fun setAnalyticsEnabled(value: Boolean) {
        AppCenter.setEnabled(value)

        Measure.stop()
        init(value, true)
        Measure.start()
    }
}
