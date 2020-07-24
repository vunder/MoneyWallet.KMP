package ru.alexeystarchikov.moneywallet.calendar

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.ActivityResultCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.contract.ActivityResultContract
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat.getColor
import androidx.fragment.app.Fragment
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.MergeAdapter
import androidx.sqlite.db.SimpleSQLiteQuery
import com.applandeo.materialcalendarview.CalendarDay
import com.applandeo.materialcalendarview.EventDay
import com.applandeo.materialcalendarview.listeners.OnCalendarPageChangeListener
import com.applandeo.materialcalendarview.listeners.OnDayClickListener
import com.leinardi.android.speeddial.SpeedDialActionItem
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.RecyclerView.OnIdClickListener
import ru.alexeystarchikov.moneywallet.RecyclerView.ScheduledTransactions.ScheduledTransactionAdapter
import ru.alexeystarchikov.moneywallet.RecyclerView.TransactionAdapter
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.databinding.FragmentCalendarViewBinding
import ru.alexeystarchikov.moneywallet.helpers.VectorDrawableCreator
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject
import kotlin.math.min

class CalendarViewFragment : Fragment() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private lateinit var binding: FragmentCalendarViewBinding
    private lateinit var observer: LifecycleObserver
    private var transactionAdapter: TransactionAdapter? = null
    private var scheduledTransactionAdapter: ScheduledTransactionAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (requireActivity().application as App).appComponent.inject(this)
        observer = LifecycleObserver(requireActivity().activityResultRegistry, ActivityResultCallback { changed ->
            if (changed)
                refreshEvents()
                showTransactionsForDay(binding.calendarView.firstSelectedDate.time)
        })
        lifecycle.addObserver(observer)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        binding = FragmentCalendarViewBinding.inflate(inflater)
        val pageListener = object : OnCalendarPageChangeListener {
            override fun onChange() {
                Handler().postDelayed({ refreshEvents() }, 150)
            }
        }
        binding.calendarView.setOnForwardPageChangeListener(pageListener)
        binding.calendarView.setOnPreviousPageChangeListener(pageListener)
        binding.calendarView.setOnDayClickListener(object : OnDayClickListener {
            override fun onDayClick(eventDay: EventDay) {
                if (binding.calendarView.selectedDates.isEmpty() || binding.calendarView.firstSelectedDate != eventDay.calendar) {
                    showTransactionsForDay(eventDay.calendar.time)
                    val day = CalendarDay(eventDay.calendar)
                    binding.calendarView.setCalendarDays(listOf(day))
                }
            }
        })
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.addButton.inflate(R.menu.menu_calendar_add_action)
        binding.addButton.setOnActionSelectedListener { actionItem: SpeedDialActionItem ->
            if (!database.accountDao.hasItems()) {
                if (context != null) {
                    AlertDialog.Builder(requireContext())
                            .setTitle(R.string.transaction_create_title)
                            .setMessage(R.string.transaction_cannot_create_without_accounts)
                            .setPositiveButton(R.string.dialog_ok, null)
                            .show()
                }
                return@setOnActionSelectedListener false
            }
            when (actionItem.id) {
                R.id.add_transaction -> {
                    observer.addTransaction(binding.calendarView.firstSelectedDate.time)
                }
                R.id.add_scheduled_transaction -> {
                    observer.addSchedule(binding.calendarView.firstSelectedDate.time)
                }
            }
            false
        }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        refreshEvents()
        showTransactionsForDay(binding.calendarView.firstSelectedDate.time)
    }

    private fun refreshEvents() {
        val events = ArrayList<EventDay>()
        for (i in -6..43) {
            val c = binding.calendarView.currentPageDate.clone() as Calendar
            c.add(Calendar.DATE, i)
            val e = getEvents(c.time)
            if (e != null)
                events.add(e)
        }
        binding.calendarView.setEvents(events)
    }

    private fun getEvents(date: Date): EventDay? {
        val transactions = database.transactionDao.getTransactions(DateTypeConverter.toString(date)).filter { x -> x.otherTransactionId == null }
        val schedules = database.scheduledTransactionDao.getSchedule(DateTypeConverter.toString(date))
        val count = min(9, transactions.size + schedules.size)
        val paths = ArrayList<VectorDrawableCreator.PathData>()
        for (i in 0 until count) {
            val color = when {
                i < schedules.size -> R.color.colorAccent
                transactions[i - schedules.size].amount > BigDecimal.ZERO -> R.color.amountPositive
                else -> R.color.amountNegative
            }
            paths.add(getDot(
                    i / 3,
                    i % 3,
                    getColor(requireContext(), color)
            ))
        }
        if (paths.isEmpty())
            return null
        val drawable = VectorDrawableCreator.getVectorDrawable(requireContext(), 24, 24, 24f, 24f, paths)
                ?: return null
        val calendar = Calendar.getInstance()
        calendar.time = date
        return EventDay(calendar, drawable)
    }

    private fun getDot(row: Int, col: Int, color: Int): VectorDrawableCreator.PathData {
        val centers = listOf(4, 12, 20)
        val data = "M${centers[col] - 3},${centers[row]}a3,3 0 1,0 6,0a3,3 0 1,0 -6,0"
        return VectorDrawableCreator.PathData(data, color)
    }

    private fun showTransactionsForDay(selectedDate: Date) {
        transactionAdapter?.mTransactionsList?.removeObservers(viewLifecycleOwner)

        scheduledTransactionAdapter = ScheduledTransactionAdapter(
                requireContext(),
                database,
                OnIdClickListener { id ->
                    observer.editSchedule(id.toInt())
                }
        )
        scheduledTransactionAdapter?.setItems(database.scheduledTransactionDao.getSchedule(DateTypeConverter.toString(selectedDate)), false)

        val query = SimpleSQLiteQuery("SELECT * FROM `Transaction` WHERE date(Date)=date(?) ORDER BY Date", arrayOf(DateTypeConverter.toString(selectedDate)))
        transactionAdapter = TransactionAdapter(
                requireContext(),
                database,
                database.transactionDao.getTransactions(query),
                OnIdClickListener { id: Long ->
                    observer.editTransaction(id.toInt())
                },
                null
        )
        transactionAdapter?.mTransactionsList?.observe(viewLifecycleOwner, androidx.lifecycle.Observer { pageList ->
            transactionAdapter?.submitList(pageList)
        })

        binding.recyclerView.adapter = MergeAdapter(scheduledTransactionAdapter, transactionAdapter)
    }

    companion object {
        fun newInstance(): CalendarViewFragment {
            val fragment = CalendarViewFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }

    abstract class ActivityContract<T> : ActivityResultContract<T, Boolean>() {
        override fun parseResult(resultCode: Int, intent: Intent?): Boolean {
            return intent?.getBooleanExtra("Changed", false) == true
        }
    }

    class ScheduleAddActivityContract : ActivityContract<Date>() {
        override fun createIntent(context: Context, input: Date): Intent =
                TransactionActivity.newScheduledIntent(context, input)
    }

    class ScheduleEditActivityContract : ActivityContract<Int>() {
        override fun createIntent(context: Context, input: Int): Intent =
                TransactionActivity.newScheduledIntent(context, input)
    }

    class TransactionAddActivityContract : ActivityContract<Date>() {
        override fun createIntent(context: Context, input: Date): Intent =
                TransactionActivity.newIntent(context, input, BigDecimal.ZERO, null)
    }

    class TransactionEditActivityContract : ActivityContract<Int>() {
        override fun createIntent(context: Context, input: Int): Intent =
                TransactionActivity.newIntent(context, input)
    }

    class LifecycleObserver(private val registry: ActivityResultRegistry, private val callback: ActivityResultCallback<Boolean>)
        : DefaultLifecycleObserver {
        private lateinit var addTransactionContent: ActivityResultLauncher<Date>
        private lateinit var editTransactionContent: ActivityResultLauncher<Int>
        private lateinit var addScheduleContent: ActivityResultLauncher<Date>
        private lateinit var editScheduleContent: ActivityResultLauncher<Int>

        override fun onCreate(owner: LifecycleOwner) {
            addTransactionContent = registry.register("${this.javaClass.simpleName}.AddTransaction", owner, TransactionAddActivityContract(), callback)
            editTransactionContent = registry.register("${this.javaClass.simpleName}.EditTransaction", TransactionEditActivityContract(), callback)
            addScheduleContent = registry.register("${this.javaClass.simpleName}.AddSchedule", owner, ScheduleAddActivityContract(), callback)
            editScheduleContent = registry.register("${this.javaClass.simpleName}.EditSchedule", owner, ScheduleEditActivityContract(), callback)
        }

        fun addTransaction(date: Date) {
            addTransactionContent.launch(date)
        }

        fun editTransaction(id: Int) {
            editTransactionContent.launch(id)
        }

        fun addSchedule(date: Date) {
            addScheduleContent.launch(date)
        }

        fun editSchedule(id: Int) {
            editScheduleContent.launch(id)
        }
    }
}
