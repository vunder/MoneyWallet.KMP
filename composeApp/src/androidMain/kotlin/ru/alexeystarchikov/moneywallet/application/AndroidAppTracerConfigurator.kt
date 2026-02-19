package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import sh.measure.android.Measure
import sh.measure.android.config.MeasureConfig

class AndroidAppTracerConfigurator(private val context: Context) : AppTracerConfigurator {
    override fun init(analyticReports: Boolean, crashReports: Boolean) {
        Measure.init(
            context,
            MeasureConfig(
                enableLogging = false,
                trackActivityIntentData = analyticReports,
                autoStart = crashReports,
                enableFullCollectionMode = analyticReports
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
