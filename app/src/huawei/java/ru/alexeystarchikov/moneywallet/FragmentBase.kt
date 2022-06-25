package ru.alexeystarchikov.moneywallet

import androidx.fragment.app.Fragment
import com.huawei.hms.analytics.HiAnalytics

open class FragmentBase: Fragment() {
    private val hiAnalyticsInstance by lazy {
        HiAnalytics.getInstance(requireContext())
    }

    override fun onStart() {
        super.onStart()
        hiAnalyticsInstance.pageStart(this.javaClass.simpleName, this.javaClass.name)
    }

    override fun onStop() {
        super.onStop()
        hiAnalyticsInstance.pageEnd(this.javaClass.simpleName)
    }
}
