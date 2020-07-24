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
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper.startScanActivity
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
    private lateinit var scheduleEditObserver: ScheduleEditLifecycleObserver
    private var transactionAdapter: TransactionAdapter? = null
    private var scheduledTransactionAdapter: ScheduledTransactionAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (requireActivity().application as App).appComponent.inject(this)
        scheduleEditObserver = ScheduleEditLifecycleObserver(requireActivity().activityResultRegistry, ActivityResultCallback { changed ->
            if (changed)
                scheduledTransactionAdapter?.setItems(
                        database.scheduledTransactionDao.getSchedule(DateTypeConverter.toString(binding.calendarView.firstSelectedDate.time)), false
                )
        })
        lifecycle.addObserver(scheduleEditObserver)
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
        binding.addButton.inflate(R.menu.menu_review_add_action)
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
                    val transactionIntent = TransactionActivity.newIntent(context, binding.calendarView.firstSelectedDate.time, BigDecimal.ZERO, null)
                    startActivity(transactionIntent)
                }
                R.id.add_scheduled_transaction -> {
                    val scheduledTransactionIntent = TransactionActivity.newScheduledIntent(context, binding.calendarView.firstSelectedDate.time)
                    startActivity(scheduledTransactionIntent)
                }
                R.id.scan_qrcode -> startScanActivity(this)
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
                    scheduleEditObserver.editSchedule(id.toInt())
                }
        )
        scheduledTransactionAdapter?.setItems(database.scheduledTransactionDao.getSchedule(DateTypeConverter.toString(selectedDate)), false)

        val query = SimpleSQLiteQuery("SELECT * FROM `Transaction` WHERE date(Date)=date(?) ORDER BY Date", arrayOf(DateTypeConverter.toString(selectedDate)))
        transactionAdapter = TransactionAdapter(
                requireContext(),
                database,
                database.transactionDao.getTransactions(query),
                OnIdClickListener { id: Long ->
                    val transactionIntent = TransactionActivity.newIntent(context, id.toInt())
                    startActivity(transactionIntent)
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

    class ScheduleEditActivityContract : ActivityResultContract<Int, Boolean>() {
        override fun createIntent(context: Context, input: Int): Intent =
                TransactionActivity.newScheduledIntent(context, input)

        override fun parseResult(resultCode: Int, intent: Intent?): Boolean {
            return intent?.getBooleanExtra("Changed", false) == true
        }
    }

    class ScheduleEditLifecycleObserver(private val registry: ActivityResultRegistry, private val callback: ActivityResultCallback<Boolean>)
        : DefaultLifecycleObserver {
        private lateinit var getContent: ActivityResultLauncher<Int>

        override fun onCreate(owner: LifecycleOwner) {
            getContent = registry.register(this.javaClass.simpleName, owner, ScheduleEditActivityContract(), callback)
        }

        fun editSchedule(id: Int) {
            getContent.launch(id)
        }
    }
}
