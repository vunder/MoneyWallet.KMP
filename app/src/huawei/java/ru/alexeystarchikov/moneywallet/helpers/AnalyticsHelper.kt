package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import com.huawei.agconnect.crash.AGConnectCrash
import com.huawei.hms.analytics.HiAnalytics
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.fillOSProperties

object AnalyticsHelper {
    fun configureAnalytics(
        context: Context,
        analyticsEnabled: Boolean,
        crashReportsEnabled: Boolean
    ) {
        try {
            HiAnalytics.getInstance(context).setAnalyticsEnabled(analyticsEnabled)
        } catch (e: Throwable) {
            CrashesHelper.logError(
                e,
                "PreferencesHelper.configureAnalytics.HiAnalytics",
                hashMapOf<String, String>().apply { fillOSProperties(context) })
        }
        try {
            AGConnectCrash.getInstance().enableCrashCollection(crashReportsEnabled)
        } catch (e: Throwable) {
            CrashesHelper.logError(
                e,
                "PreferencesHelper.configureAnalytics.AGConnectCrash",
                hashMapOf<String, String>().apply { fillOSProperties(context) })
        }
    }
}
