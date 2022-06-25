package ru.alexeystarchikov.moneywallet.calendar

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContract
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat.getColor
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.sqlite.db.SimpleSQLiteQuery
import com.applandeo.materialcalendarview.CalendarDay
import com.applandeo.materialcalendarview.EventDay
import com.applandeo.materialcalendarview.listeners.OnCalendarPageChangeListener
import com.applandeo.materialcalendarview.listeners.OnDayClickListener
import com.leinardi.android.speeddial.SpeedDialActionItem
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentCalendarViewBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.VectorDrawableCreator
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.recyclerView.TransactionAdapter
import ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions.ScheduledTransactionAdapter
import ru.alexeystarchikov.moneywallet.viewModels.CalendarViewModel
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject
import kotlin.math.min

class CalendarViewFragment : FragmentBase() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private lateinit var viewModel: CalendarViewModel
    private var _binding: FragmentCalendarViewBinding? = null
    private val binding get() = _binding!!
    private var transactionAdapter: TransactionAdapter? = null
    private var scheduledTransactionAdapter: ScheduledTransactionAdapter? = null
    private val addScheduledTransactionObserver =
        registerForActivityResult(ScheduleAddActivityContract(), ::transactionCallback)
    private val editScheduledTransactionObserver =
        registerForActivityResult(ScheduleEditActivityContract(), ::transactionCallback)
    private val addTransactionObserver =
        registerForActivityResult(TransactionAddActivityContract(), ::transactionCallback)
    private val editTransactionObserver =
        registerForActivityResult(TransactionEditActivityContract(), ::transactionCallback)
    private lateinit var job: Job

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (requireActivity().application as App).appComponent.inject(this)
        viewModel =
            ViewModelProvider(requireActivity(), viewModelFactory)[CalendarViewModel::class.java]
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCalendarViewBinding.inflate(inflater, container, false)
        val pageListener = object : OnCalendarPageChangeListener {
            override fun onChange() {
                lifecycleScope.launch {
                    refreshEvents()
                }
                lifecycleScope.launch {
                    showTransactionsForDay(binding.calendarView.firstSelectedDate.time)
                }
            }
        }
        binding.calendarView.setOnForwardPageChangeListener(pageListener)
        binding.calendarView.setOnPreviousPageChangeListener(pageListener)
        binding.calendarView.setOnDayClickListener(object : OnDayClickListener {
            override fun onDayClick(eventDay: EventDay) {
                if (binding.calendarView.selectedDates.isEmpty() || binding.calendarView.firstSelectedDate != eventDay.calendar) {
                    lifecycleScope.launch {
                        showTransactionsForDay(eventDay.calendar.time)
                    }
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
                    addTransactionObserver.launch(binding.calendarView.firstSelectedDate.time)
                }
                R.id.add_scheduled_transaction -> {
                    addScheduledTransactionObserver.launch(binding.calendarView.firstSelectedDate.time)
                }
            }
            false
        }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        lifecycleScope.launch {
            refreshEvents()
        }
        lifecycleScope.launch {
            showTransactionsForDay(binding.calendarView.firstSelectedDate.time)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        addTransactionObserver.unregister()
        editTransactionObserver.unregister()
        addScheduledTransactionObserver.unregister()
        editScheduledTransactionObserver.unregister()
    }

    private fun transactionCallback(changed: Boolean) {
        if (changed)
            refreshCalendar()
    }

    private fun refreshCalendar() {
        lifecycleScope.launch {
            refreshEvents()
        }
        lifecycleScope.launch {
            showTransactionsForDay(binding.calendarView.firstSelectedDate.time)
        }
    }

    private suspend fun refreshEvents() {
        val events = ArrayList<EventDay>()
        for (i in -6..43) {
            val c = binding.calendarView.currentPageDate.clone() as Calendar
            c.add(Calendar.DATE, i)
            val e = getEvents(c.time)
            if (e != null)
                events.add(e)
        }
        withContext(Dispatchers.Main) {
            binding.calendarView.setEvents(events)
        }
    }

    private fun getEvents(date: Date): EventDay? {
        val transactions = database.transactionDao.getTransactions(DateTypeConverter.toString(date))
            .filter { x -> x.otherTransactionId == null }
        val schedules =
            database.scheduledTransactionDao.getSchedule(DateTypeConverter.toString(date))
        val count = min(9, transactions.size + schedules.size)
        val paths = ArrayList<VectorDrawableCreator.PathData>()
        for (i in 0 until count) {
            val color = when {
                i < schedules.size -> R.color.colorAccent
                transactions[i - schedules.size].amount > BigDecimal.ZERO -> R.color.amountPositive
                else -> R.color.amountNegative
            }
            paths.add(
                getDot(
                    i / 3,
                    i % 3,
                    getColor(requireContext(), color)
                )
            )
        }
        if (paths.isEmpty())
            return null
        val drawable =
            VectorDrawableCreator.getVectorDrawable(requireContext(), 24, 24, 24f, 24f, paths)
                ?: return null
        val calendar = Calendar.getInstance()
        calendar.time = date
        return EventDay(calendar, drawable)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun getDot(row: Int, col: Int, color: Int): VectorDrawableCreator.PathData {
        val centers = listOf(4, 12, 20)
        val data = "M${centers[col] - 3},${centers[row]}a3,3 0 1,0 6,0a3,3 0 1,0 -6,0"
        return VectorDrawableCreator.PathData(data, color)
    }

    private suspend fun showTransactionsForDay(selectedDate: Date) {
        if (::job.isInitialized)
            job.cancel()
        job = Job()

        if (scheduledTransactionAdapter == null)
            database.currencyDao.mainCurrency()
                .take(1)
                .collect { mainCurrency ->
                    val preserveDecimals = PreferencesHelper.getPreserveDecimals(requireContext())
                    mainCurrency.setPreserveDecimals(preserveDecimals)
                    scheduledTransactionAdapter = ScheduledTransactionAdapter(
                        mainCurrency,
                        PreferencesHelper.getTransactionDateFormat(requireContext()),
                        { id -> editScheduledTransactionObserver.launch(id) }
                    )
                }

        val preserveDecimals = PreferencesHelper.getPreserveDecimals(requireContext())
        combine(
            database.scheduledTransactionDao
                .getScheduleFlow(DateTypeConverter.toString(selectedDate)),
            database.currencyDao.observeAll()
        ) { details, currencies ->
            currencies.forEach { it.setPreserveDecimals(preserveDecimals) }
            val mainCurrency = currencies.first { it.isMain }
            details.forEach { item ->
                item.currency =
                    currencies.firstOrNull { it.id == item.account?.currencyId }
                        ?: mainCurrency
//                item.rate =
//                    rates.firstOrNull { rate -> rate.parentCurrencyId == item.currency?.id }?.rate
//                        ?: 1.0
            }
            details
        }
            .take(1)
            .collect {
                withContext(Dispatchers.Main) {
                    scheduledTransactionAdapter?.setItems(it, false, requireContext())
                }
            }

        val query = SimpleSQLiteQuery(
            "SELECT * FROM `Transaction` WHERE date(Date)=date(?) ORDER BY Date",
            arrayOf(DateTypeConverter.toString(selectedDate))
        )
        if (transactionAdapter == null)
            transactionAdapter = TransactionAdapter(
                requireContext(),
                database,
                database.transactionDao.getTransactions(query),
                { editTransactionObserver.launch(it) },
                null
            )
        else
            transactionAdapter?.setDataSourceFactory(database.transactionDao.getTransactions(query))

        withContext(Dispatchers.Main) {
            if (binding.recyclerView.adapter == null)
                binding.recyclerView.adapter =
                    ConcatAdapter(scheduledTransactionAdapter, transactionAdapter)
        }

        viewLifecycleOwner.lifecycleScope.launch(job) {
            transactionAdapter?.transactionsPager?.flow?.collectLatest { pagingData ->
                transactionAdapter?.submitData(pagingData)
            }
        }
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

    class ScheduleEditActivityContract : ActivityContract<UUID>() {
        override fun createIntent(context: Context, input: UUID): Intent =
            TransactionActivity.newScheduledIntent(context, input)
    }

    class TransactionAddActivityContract : ActivityContract<Date>() {
        override fun createIntent(context: Context, input: Date): Intent =
            TransactionActivity.newIntent(context, input, BigDecimal.ZERO, null)
    }

    class TransactionEditActivityContract : ActivityContract<UUID>() {
        override fun createIntent(context: Context, input: UUID): Intent =
            TransactionActivity.newIntent(context, input)
    }
}
