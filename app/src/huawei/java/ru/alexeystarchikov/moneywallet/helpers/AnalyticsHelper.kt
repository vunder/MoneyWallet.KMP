package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import com.huawei.agconnect.apms.APMS
import com.huawei.agconnect.crash.AGConnectCrash
import com.huawei.hms.analytics.HiAnalytics
import com.huawei.hms.analytics.HiAnalyticsTools

object AnalyticsHelper {
    fun configureAnalytics(
        context: Context,
        analyticsEnabled: Boolean,
        crashReportsEnabled: Boolean
    ) {
        try {
            if (analyticsEnabled)
                HiAnalyticsTools.enableLog()
        } catch (e: Throwable) {
            CrashesHelper.logError(
                e,
                "PreferencesHelper.configureAnalytics.HiAnalyticsTools",
                hashMapOf<String, String>().apply { fillOSProperties(context) })
        }
        try {
            HiAnalytics.getInstance(context).setAnalyticsEnabled(analyticsEnabled)
        } catch (e: Throwable) {
            CrashesHelper.logError(
                e,
                "PreferencesHelper.configureAnalytics.HiAnalytics",
                hashMapOf<String, String>().apply { fillOSProperties(context) })
        }
        try {
            APMS.getInstance().enableAnrMonitor(crashReportsEnabled)
        } catch (e: Throwable) {
            CrashesHelper.logError(
                e,
                "PreferencesHelper.configureAnalytics.enableAnrMonitor",
                hashMapOf<String, String>().apply { fillOSProperties(context) })
        }
        try {
            APMS.getInstance().enableCollection(analyticsEnabled)
            APMS.getInstance().setUserPrivacyAgreed(analyticsEnabled)
        } catch (e: Throwable) {
            CrashesHelper.logError(
                e,
                "PreferencesHelper.configureAnalytics.enableCollection",
                hashMapOf<String, String>().apply { fillOSProperties(context) })
        }
        try {
            AGConnectCrash.getInstance()?.enableCrashCollection(crashReportsEnabled)
        } catch (e: Throwable) {
            CrashesHelper.logError(
                e,
                "PreferencesHelper.configureAnalytics.AGConnectCrash",
                hashMapOf<String, String>().apply { fillOSProperties(context) })
        }
    }
}
