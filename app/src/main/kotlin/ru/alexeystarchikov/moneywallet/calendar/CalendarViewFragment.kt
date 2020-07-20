package ru.alexeystarchikov.moneywallet.calendar

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.applandeo.materialcalendarview.EventDay
import java.util.*
import ru.alexeystarchikov.moneywallet.databinding.FragmentCalendarViewBinding

class CalendarViewFragment : Fragment() {
    private const RADIUS = 3

    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private lateinit var binding: FragmentCalendarViewBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (requireActivity().application as App).appComponent.inject(this)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        binding = FragmentCalendarViewBinding.inflate(inflater)
        return binding.root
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

    private fun getEvents(date: Date): EventDay {
        val transactions: List<Transaction> = database.getTransactionDao().getTransactions(date)
        val count = Math.min(9, transactons.size())
        val paths = ArrayList<PathData>()
        for (var i = 0; i < count; ++i) {
            paths.add(getDot(
                i / 3,
                i % 3,
                transactions.get(i).getAmount().compareTo(BigDecimal.ZERO) > 0 ? R.color.amountPositive : R.color.amountNegative
            ))
        }
        val drawable = VectorDrawableCreator.getVectorDrawable(requireContext(), 24, 24, 24, 24, true, 0, 0, paths)
        return EventDay(it.Date, drawable)
    }

    private fun getDot(row: Integer, col: Integer, color: Integer): PathData {
        val centers = listOf(4, 12, 20)
        return PathData("M" + (centers[col] - RADIUS) + "," + centers[col] + "a3,3 0 1,0 6,0a3,3 0 1,0 -6,0")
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
