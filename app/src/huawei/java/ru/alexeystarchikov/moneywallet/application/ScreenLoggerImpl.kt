package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import com.huawei.hms.analytics.HiAnalytics

class ScreenLoggerImpl(context: Context) : ScreenLogger {
    private val hiAnalyticsInstance by lazy {
        HiAnalytics.getInstance(context)
    }

    override fun pageStart(pageName: String, pageClass: String) {
        hiAnalyticsInstance.pageStart(this.javaClass.simpleName, this.javaClass.name)
    }

    override fun pageEnd(pageName: String) {
        hiAnalyticsInstance.pageEnd(this.javaClass.simpleName)
    }
}
