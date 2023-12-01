package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.os.Build
import androidx.core.os.bundleOf
import com.google.android.gms.common.GoogleApiAvailability
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.ktx.Firebase
import ru.alexeystarchikov.moneywallet.BuildConfig

class PlatformAppTracerConfiguratorImpl(
    private val context: Context
) : PlatformAppTracerConfigurator {
    override fun setCrashReportEnabled(value: Boolean) {
    }

    override fun autoSendCrashReports(value: Boolean) {
    }

    override fun setAnalyticsEnabled(value: Boolean) {
        if (GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(context) == com.google.android.gms.common.ConnectionResult.SUCCESS
        ) {
            Firebase.analytics.setAnalyticsCollectionEnabled(value)
            if (value) {
                val parameters = bundleOf(
                    "StoreFlavor" to BuildConfig.FLAVOR,
                    "Device" to "${Build.MANUFACTURER} ${Build.MODEL}"
                )
                Firebase.analytics.setDefaultEventParameters(parameters)
            }
        }
    }
}
