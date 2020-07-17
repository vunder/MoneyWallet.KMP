package ru.alexeystarchikov.moneywallet.calendar

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import ru.alexeystarchikov.moneywallet.R

class CalendarViewFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_calendar_view, container, false)
    }

    companion object {
        fun newInstance(): CalendarViewFragment {
            val fragment = CalendarViewFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}