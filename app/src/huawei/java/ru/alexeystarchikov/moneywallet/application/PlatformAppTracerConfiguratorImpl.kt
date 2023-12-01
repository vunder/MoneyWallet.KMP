package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import com.huawei.agconnect.apms.APMS
import com.huawei.agconnect.crash.AGConnectCrash
import com.huawei.hms.analytics.HiAnalytics
import com.huawei.hms.analytics.HiAnalyticsTools
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.fillOSProperties

class PlatformAppTracerConfiguratorImpl(
    private val context: Context
) : PlatformAppTracerConfigurator {
    override fun setCrashReportEnabled(value: Boolean) {
        try {
            APMS.getInstance().enableAnrMonitor(value)
        } catch (e: Throwable) {
            CrashesHelper.logError(
                e,
                "PreferencesHelper.configureAnalytics.enableAnrMonitor",
                hashMapOf<String, String>().apply { fillOSProperties(context) })
        }
        try {
            AGConnectCrash.getInstance()?.enableCrashCollection(value)
        } catch (e: Throwable) {
            CrashesHelper.logError(
                e,
                "PreferencesHelper.configureAnalytics.AGConnectCrash",
                hashMapOf<String, String>().apply { fillOSProperties(context) })
        }
    }

    override fun autoSendCrashReports(value: Boolean) {
    }

    override fun setAnalyticsEnabled(value: Boolean) {
        try {
            if (value)
                HiAnalyticsTools.enableLog()
        } catch (e: Throwable) {
            CrashesHelper.logError(
                e,
                "PreferencesHelper.configureAnalytics.HiAnalyticsTools",
                hashMapOf<String, String>().apply { fillOSProperties(context) })
        }
        try {
            HiAnalytics.getInstance(context).setAnalyticsEnabled(value)
        } catch (e: Throwable) {
            CrashesHelper.logError(
                e,
                "PreferencesHelper.configureAnalytics.HiAnalytics",
                hashMapOf<String, String>().apply { fillOSProperties(context) })
        }
        try {
            APMS.getInstance().enableCollection(value)
            APMS.getInstance().setUserPrivacyAgreed(value)
        } catch (e: Throwable) {
            CrashesHelper.logError(
                e,
                "PreferencesHelper.configureAnalytics.enableCollection",
                hashMapOf<String, String>().apply { fillOSProperties(context) })
        }
    }
}
