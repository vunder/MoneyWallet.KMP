package ru.alexeystarchikov.moneywallet.calendar

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity

class CalendarViewActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment {
        return CalendarViewFragment.newInstance()
    }

    companion object {
        fun newIntent(packageContext: Context?): Intent {
            return Intent(packageContext, CalendarViewActivity::class.java)
        }
    }
}