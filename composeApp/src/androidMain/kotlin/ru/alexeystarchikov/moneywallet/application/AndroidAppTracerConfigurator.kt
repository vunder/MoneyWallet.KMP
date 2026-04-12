package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import sh.measure.android.Measure
import sh.measure.android.config.MeasureConfig

class AndroidAppTracerConfigurator(private val context: Context) : AppTracerConfigurator {
    private var initialized = false
    private var _analyticReports: Boolean = false
    private var _crashReports: Boolean = false

    override fun init(analyticReports: Boolean, crashReports: Boolean) {
        if (initialized && analyticReports == _analyticReports && crashReports == _crashReports)
            return
        initialized = true
        _analyticReports = analyticReports
        _crashReports = crashReports
        Measure.init(
            context,
            MeasureConfig(
                enableLogging = false,
                trackActivityIntentData = analyticReports,
                autoStart = crashReports || analyticReports,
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
        Measure.stop()
        init(_analyticReports, value)
        Measure.start()
    }

    override fun setAnalyticsEnabled(value: Boolean) {
        Measure.stop()
        init(value, _crashReports)
        Measure.start()
    }
}
