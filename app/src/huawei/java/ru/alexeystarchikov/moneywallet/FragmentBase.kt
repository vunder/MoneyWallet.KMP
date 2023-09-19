package ru.alexeystarchikov.moneywallet

import androidx.fragment.app.Fragment
import ru.alexeystarchikov.moneywallet.helpers.AnalyticsWrapper

open class FragmentBase: Fragment() {
    private val wrapperInstance by lazy {
        AnalyticsWrapper(requireContext())
    }

    override fun onStart() {
        super.onStart()
        wrapperInstance.pageStart(this.javaClass.simpleName, this.javaClass.name)
    }

    override fun onStop() {
        super.onStop()
        wrapperInstance.pageEnd(this.javaClass.simpleName)
    }
}
