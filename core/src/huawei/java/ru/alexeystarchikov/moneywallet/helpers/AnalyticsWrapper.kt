package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import com.huawei.hms.analytics.HiAnalytics

class AnalyticsWrapper(
    context: Context
) {
    private val hiAnalyticsInstance = HiAnalytics.getInstance(context)

    fun pageStart(pageName: String, pageClassOverride: String) =
        hiAnalyticsInstance.pageStart(pageName, pageClassOverride)

    fun pageEnd(pageName: String) =
        hiAnalyticsInstance.pageEnd(pageName)
}
