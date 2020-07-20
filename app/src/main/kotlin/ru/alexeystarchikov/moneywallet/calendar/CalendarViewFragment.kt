package ru.alexeystarchikov.moneywallet.calendar

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.applandeo.materialcalendarview.EventDay
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.FragmentCalendarViewBinding
import java.util.*

class CalendarViewFragment : Fragment() {
    private lateinit var binding:FragmentCalendarViewBinding

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        binding = FragmentCalendarViewBinding.inflate(inflater)
        return binding.root;
//        return inflater.inflate(R.layout.fragment_calendar_view, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val c1 = Calendar.getInstance()
        c1.add(Calendar.DATE, -2)
        val c2 = Calendar.getInstance()
        c2.add(Calendar.DATE, -5)
        val c3 = Calendar.getInstance()
        c3.add(Calendar.DATE, -3)
//        val events = listOf(
//            EventDay(c1, R.drawable.ic_dot_one_black_24dp),
//            EventDay(c2, R.drawable.ic_dot_two_black_24dp),
//            EventDay(c3, R.drawable.ic_dot_three_black_24dp)
//        )
//        binding.calendarView.setEvents(events);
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