package ru.alexeystarchikov.moneywallet.calendar

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContract
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.view.children
import androidx.fragment.app.activityViewModels
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.sqlite.db.SimpleSQLiteQuery
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.CalendarMonth
import com.kizitonwose.calendar.core.DayPosition
import com.kizitonwose.calendar.core.daysOfWeek
import com.kizitonwose.calendar.core.firstDayOfWeekFromLocale
import com.kizitonwose.calendar.core.nextMonth
import com.kizitonwose.calendar.core.previousMonth
import com.kizitonwose.calendar.view.MonthDayBinder
import com.kizitonwose.calendar.view.MonthHeaderFooterBinder
import com.kizitonwose.calendar.view.ViewContainer
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.CalendarDayLayoutBinding
import ru.alexeystarchikov.moneywallet.databinding.CalendarDayLegendContainerBinding
import ru.alexeystarchikov.moneywallet.databinding.FragmentCalendarViewBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.VectorDrawableCreator
import ru.alexeystarchikov.moneywallet.helpers.getResourceColor
import ru.alexeystarchikov.moneywallet.helpers.systemPrimaryColor
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.recyclerView.TransactionAdapter
import ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions.ScheduledTransactionAdapter
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.math.min

data class DayInfo(val schedule: Int, val transfer: Int, val income: Int, val expense: Int)

@AndroidEntryPoint
class CalendarViewFragment : FragmentBase() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    private val viewModel: CalendarViewModel by activityViewModels()
    private var _binding: FragmentCalendarViewBinding? = null
    private val binding get() = _binding!!
    private lateinit var transactionAdapter: TransactionAdapter
    private lateinit var scheduledTransactionAdapter: ScheduledTransactionAdapter
    private val addScheduledTransactionObserver =
        registerForActivityResult(ScheduleAddActivityContract(), ::transactionCallback)
    private val editScheduledTransactionObserver =
        registerForActivityResult(ScheduleEditActivityContract(), ::transactionCallback)
    private val addTransactionObserver =
        registerForActivityResult(TransactionAddActivityContract(), ::transactionCallback)
    private val editTransactionObserver =
        registerForActivityResult(TransactionEditActivityContract(), ::transactionCallback)
    private lateinit var job: Job

    private val info = mutableMapOf<LocalDate, DayInfo>()


    class MonthViewContainer(view: View) : ViewContainer(view) {
        val legendLayout = CalendarDayLegendContainerBinding.bind(view).root
    }

    class DayViewContainer(view: View) : ViewContainer(view) {
        val textView: TextView
        val imageView: ImageView

        init {
            val binding = CalendarDayLayoutBinding.bind(view)
            textView = binding.calendarDayText
            imageView = binding.calendarDayImage
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCalendarViewBinding.inflate(inflater, container, false)

        binding.calendarView.monthHeaderBinder = object :
            MonthHeaderFooterBinder<MonthViewContainer> {
            override fun create(view: View): MonthViewContainer = MonthViewContainer(view)

            override fun bind(container: MonthViewContainer, data: CalendarMonth) {
                // Setup each header day text if we have not done that already.
                if (container.legendLayout.tag == null) {
                    container.legendLayout.tag = data.yearMonth
                    val daysOfWeek = daysOfWeek()
                    container.legendLayout.children.map { it as TextView }
                        .forEachIndexed { index, tv ->
                            tv.text = daysOfWeek[index].getDisplayName(
                                TextStyle.SHORT,
                                Locale.getDefault()
                            )//.uppercase()
//                            tv.setTextColorRes(R.color.white)
                            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
//                            tv.typeface = typeFace
                        }
                }
            }
        }
        binding.calendarView.dayBinder = object : MonthDayBinder<DayViewContainer> {
            override fun create(view: View): DayViewContainer = DayViewContainer(view)

            override fun bind(container: DayViewContainer, data: CalendarDay) {
                container.textView.text = data.date.dayOfMonth.toString()
                if (data.position == DayPosition.OutDate || data.position == DayPosition.InDate) {
                    val primaryColor =
                        container.view.context.getResourceColor(android.R.attr.textColorPrimaryInverse)
                    if (primaryColor != -1)
                        container.textView.setTextColor(primaryColor)
                }
                info[data.date]?.let {
                    container.textView.gravity = Gravity.END or Gravity.TOP
                    container.textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                    getDrawable(it)?.let { src ->
                        container.imageView.setImageDrawable(src)
                        container.imageView.visibility = View.VISIBLE
                    } ?: run {
                        container.imageView.visibility = View.GONE
                    }
                    (container.textView.layoutParams as RelativeLayout.LayoutParams).apply {
                        removeRule(RelativeLayout.CENTER_IN_PARENT)
                        addRule(RelativeLayout.ALIGN_PARENT_END)
                        addRule(RelativeLayout.ALIGN_PARENT_TOP)
                    }
                } ?: run {
                    (container.textView.layoutParams as RelativeLayout.LayoutParams).apply {
                        removeRule(RelativeLayout.ALIGN_PARENT_END)
                        removeRule(RelativeLayout.ALIGN_PARENT_TOP)
                        addRule(RelativeLayout.CENTER_IN_PARENT)
                    }
                    container.textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                    container.imageView.visibility = View.GONE
                }
                container.view.setOnClickListener {
                    CoroutineScope(Dispatchers.IO).launch {
                        val selectedDate = Date.from(
                            data.date.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()
                        )
                        showTransactionsForDay(selectedDate)
                    }
//                    val day = CalendarDay(eventDay.calendar)
//                    binding.calendarView.setCalendarDays(listOf(day))
                }
            }
        }

        binding.calendarView.monthScrollListener = { month ->
            binding.monthYearText.text =
                "${
                    month.yearMonth.month.getDisplayName(
                        TextStyle.FULL,
                        Locale.getDefault()
                    )
                } ${month.yearMonth.year}"
            CoroutineScope(Dispatchers.IO).launch {
                refreshEvents()
            }
//                CoroutineScope(Dispatchers.IO).launch {
//                    showTransactionsForDay(binding.calendarView.firstSelectedDate.time)
//                }
        }

        binding.nextMonthImage.setOnClickListener {
            binding.calendarView.findFirstVisibleMonth()?.let {
                binding.calendarView.smoothScrollToMonth(it.yearMonth.nextMonth)
            }
        }

        binding.previousMonthImage.setOnClickListener {
            binding.calendarView.findFirstVisibleMonth()?.let {
                binding.calendarView.smoothScrollToMonth(it.yearMonth.previousMonth)
            }
        }

        val currentMonth = YearMonth.now()
        val startMonth = currentMonth.minusMonths(100)  // Adjust as needed
        val endMonth = currentMonth.plusMonths(100)  // Adjust as needed
        val firstDayOfWeek = firstDayOfWeekFromLocale() // Available from the library
        binding.calendarView.setup(startMonth, endMonth, firstDayOfWeek)
        binding.calendarView.scrollToMonth(currentMonth)

        transactionAdapter = TransactionAdapter(
            requireContext(),
            database,
            { editTransactionObserver.launch(it) },
            null
        )
        scheduledTransactionAdapter = ScheduledTransactionAdapter(
            Currency(),
            PreferencesHelper.getTransactionDateFormat(requireContext()),
            { id -> editScheduledTransactionObserver.launch(id) }
        )
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = ConcatAdapter(scheduledTransactionAdapter, transactionAdapter)
        }

        binding.addButton.setOnClickListener {
            if (!database.accountDao.hasItems()) {
                if (context != null) {
                    AlertDialog.Builder(requireContext())
                        .setTitle(R.string.transaction_create_title)
                        .setMessage(R.string.transaction_cannot_create_without_accounts)
                        .setPositiveButton(R.string.dialog_ok, null)
                        .show()
                }
                return@setOnClickListener
            }

//            addTransactionObserver.launch(binding.calendarView.firstSelectedDate.time)
        }

        // Setting toolbar color programmatically
        binding.toolbar.setBackgroundColor(requireContext().systemPrimaryColor)

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

//        CoroutineScope(Dispatchers.IO).launch {
//            refreshEvents()
//        }
//        CoroutineScope(Dispatchers.IO).launch {
//            showTransactionsForDay(binding.calendarView.firstSelectedDate.time)
//        }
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
        CoroutineScope(Dispatchers.IO).launch {
            refreshEvents()
        }
        CoroutineScope(Dispatchers.IO).launch {
//            showTransactionsForDay(binding.calendarView.firstSelectedDate.time)
        }
    }

    private suspend fun refreshEvents() {
        if (_binding == null)
            return
        Log.d("Calendar", "${binding.calendarView.findFirstVisibleDay()}")
        Log.d("Calendar", "${binding.calendarView.findLastVisibleDay()}")

        val startDate = Date.from(
            binding.calendarView.findFirstVisibleDay()?.date?.atStartOfDay()
                ?.atZone(ZoneId.systemDefault())?.toInstant() ?: Instant.now()
        )
        val endDate = Date.from(
            binding.calendarView.findLastVisibleDay()?.date?.atStartOfDay()
                ?.atZone(ZoneId.systemDefault())?.toInstant() ?: Instant.now()
        )

        val transactionQuery = SimpleSQLiteQuery(
            "SELECT * FROM `Transaction` WHERE date(Date)>=date(?) AND date(Date)<=date(?) ORDER BY Date",
            arrayOf(DateTypeConverter.toString(startDate), DateTypeConverter.toString(endDate))
        )
        val transactions = database.transactionDao.getTransactionsFlow(transactionQuery).first()
        val scheduledTransactionQuery = SimpleSQLiteQuery(
            "SELECT * FROM `ScheduledTransaction` WHERE date(NextPayDate)>=date(?) AND date(NextPayDate)<=date(?) ORDER BY NextPayDate",
            arrayOf(DateTypeConverter.toString(startDate), DateTypeConverter.toString(endDate))
        )
        val schedules =
            database.scheduledTransactionDao.getScheduleFlow(scheduledTransactionQuery).first()

        info.clear()
        val sg = schedules.groupBy {
            it.date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate().atStartOfDay()
                .toLocalDate()
        }
        val tg = transactions.groupBy {
            it.date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate().atStartOfDay()
                .toLocalDate()
        }
        (sg.keys + tg.keys).forEach {
            val sc = sg[it]?.count() ?: 0
            val tc = tg[it]?.count { i -> i.otherTransactionId != null } ?: 0
            val ic = tg[it]?.count { i -> i.amount > BigDecimal.ZERO } ?: 0
            val ec = tg[it]?.count { i -> i.amount <= BigDecimal.ZERO } ?: 0
            val data = DayInfo(sc, tc, ic, ec)
            if ((sc + tc + ic + ec) > 0)
                info[it] = data
        }
        withContext(Dispatchers.Main) {
            binding.calendarView.notifyCalendarChanged()
//            info.forEach { binding.calendarView.notifyDateChanged() }
        }
    }

    private fun getDrawable(data: DayInfo): Drawable? {
        val count = min(9, data.schedule + data.transfer + data.income + data.expense)
        val paths = ArrayList<VectorDrawableCreator.PathData>()
        for (i in 0 until count) {
            val color = when {
                i < data.schedule -> R.color.colorAccentLight// R.color.colorAccent
                i < data.schedule + data.transfer -> R.color.amountTransfer
                i < data.schedule + data.transfer + data.income -> R.color.amountPositive
                else -> R.color.amountNegative
            }
            paths.add(
                getDot(
                    i / 3,
                    i % 3,
                    ContextCompat.getColor(requireContext(), color)
                )
            )
        }
        if (paths.isEmpty())
            return null

        val drawable =
            VectorDrawableCreator.getVectorDrawable(requireContext(), 24, 24, 24f, 24f, paths)
                ?: return null

        return drawable
    }

//    private fun getEvents(date: Date): EventDay? {
//        val transactions = database.transactionDao.getTransactions(DateTypeConverter.toString(date))
////            .filter { x -> x.otherTransactionId == null }
//        val schedules =
//            database.scheduledTransactionDao.getSchedule(DateTypeConverter.toString(date))
//        val count = min(9, transactions.size + schedules.size)
//        val paths = ArrayList<VectorDrawableCreator.PathData>()
//        for (i in 0 until count) {
//            val color = when {
//                i < schedules.size -> R.color.colorAccentLight// R.color.colorAccent
//                transactions[i - schedules.size].otherTransactionId != null -> R.color.amountTransfer
//                transactions[i - schedules.size].amount > BigDecimal.ZERO -> R.color.amountPositive
//                else -> R.color.amountNegative
//            }
//            paths.add(
//                getDot(
//                    i / 3,
//                    i % 3,
//                    getColor(requireContext(), color)
//                )
//            )
//        }
//        if (paths.isEmpty())
//            return null
//        val drawable =
//            VectorDrawableCreator.getVectorDrawable(requireContext(), 24, 24, 24f, 24f, paths)
//                ?: return null
//        val calendar = Calendar.getInstance()
//        calendar.time = date
//        return EventDay(calendar, drawable)
//    }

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

        val preserveDecimals = PreferencesHelper.getPreserveDecimals(requireContext())
        CoroutineScope(Dispatchers.IO).launch {
            combine(
                database.scheduledTransactionDao
                    .getScheduleOnDate(DateTypeConverter.toString(selectedDate)),
                database.currencyRepo.observeAll
            ) { details, currencies ->
                currencies.forEach { it.setPreserveDecimals(preserveDecimals) }
                val mainCurrency = currencies.first { it.isMain }
                details.forEach { item ->
                    item.currency =
                        currencies.firstOrNull { it.id == item.account?.currencyId }
                            ?: mainCurrency
                }
                details
            }
                .take(1)
                .collect {
                    withContext(Dispatchers.Main) {
                        scheduledTransactionAdapter.setItems(it, false, requireContext())
                    }
                }
        }

        CoroutineScope(Dispatchers.IO).launch(job) {
            val query = SimpleSQLiteQuery(
                "SELECT * FROM `Transaction` WHERE date(Date)=date(?) ORDER BY Date",
                arrayOf(DateTypeConverter.toString(selectedDate))
            )
            val factory = database.transactionDao.getTransactions(query)
            val config = PagingConfig(
                enablePlaceholders = true,
                prefetchDistance = 50,
                pageSize = 25,
                initialLoadSize = 50
            )
            Pager(config, pagingSourceFactory = factory.asPagingSourceFactory()).flow
                .take(1)
                .collect { transactionAdapter.submitData(it) }
        }
    }

    companion object {
        fun newInstance(): CalendarViewFragment =
            CalendarViewFragment().apply {
                arguments = Bundle()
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
