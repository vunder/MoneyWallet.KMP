package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.ktx.Firebase

class PlatformAppTracerConfiguratorImpl(context: Context) : PlatformAppTracerConfigurator {
    override fun setCrashReportEnabled(value: Boolean) {
    }

    override fun autoSendCrashReports(value: Boolean) {
    }

    override fun setAnalyticsEnabled(value: Boolean) {
        Firebase.analytics.setAnalyticsCollectionEnabled(value)
    }
}
