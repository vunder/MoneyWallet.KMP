package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.core.content.edit
import com.microsoft.appcenter.analytics.Analytics
import com.microsoft.appcenter.crashes.Crashes

class AppTracerConfiguratorImpl(context: Context) : AppTracerConfigurator {
    private val _preferences = context.getSharedPreferences("AppCenter", Context.MODE_PRIVATE)

    override fun setCrashReportEnabled(value: Boolean) {
        Crashes.setEnabled(value)
        Crashes.notifyUserConfirmation(if (value) Crashes.SEND else Crashes.DONT_SEND)
    }

    override fun autoSendCrashReports(value: Boolean) {
        if (value) {
            Crashes.notifyUserConfirmation(Crashes.ALWAYS_SEND)
        } else {
            _preferences.edit {
                remove(Crashes.PREF_KEY_ALWAYS_SEND)
            }
        }
    }

    override fun setAnalyticsEnabled(value: Boolean) {
        Analytics.setEnabled(value)
    }
}
