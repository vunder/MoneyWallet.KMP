package ru.alexeystarchikov.moneywallet.calendar

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.activityViewModels
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.sqlite.db.SimpleSQLiteQuery
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.DayPosition
import com.kizitonwose.calendar.core.daysOfWeek
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.VectorDrawableCreator
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.recyclerView.TransactionAdapter
import ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions.ScheduledTransactionAdapter
import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.math.min

@AndroidEntryPoint
class CalendarViewFragment : ComposableFragmentBase() {
    // FragmentBase() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    private val viewModel: CalendarViewModel by activityViewModels()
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

    private val info = mutableMapOf<LocalDate, List<Pair<Date, Int>>>()
    private var selectedDate: LocalDate? = null


//    class MonthViewContainer(view: View) : ViewContainer(view) {
//        val legendLayout = CalendarDayLegendContainerBinding.bind(view).root
//    }
//
//    class DayViewContainer(
//        view: View,
//        onClick: (CalendarDay) -> Unit
//    ) : ViewContainer(view) {
//        val binding = CalendarDayLayoutBinding.bind(view)
//        lateinit var day: CalendarDay
//
//        init {
//            view.setOnClickListener {
//                if (day.position == DayPosition.MonthDate)
//                    onClick.invoke(day)
//            }
//        }
//    }

    @Composable
    override fun ComposableContent() {
        Calendar()
    }

    @Composable
    fun Calendar() {
        val uiState = viewModel.state
        val infos = viewModel.infos
        val currentMonth = remember { YearMonth.now() }
        val startMonth = remember { currentMonth.minusMonths(100) } // Adjust as needed
        val endMonth = remember { currentMonth.plusMonths(100) } // Adjust as needed
        val daysOfWeek = remember { daysOfWeek() }

        val calendarState = rememberCalendarState(
            startMonth = startMonth,
            endMonth = endMonth,
            firstVisibleMonth = uiState.currentMonth,
            firstDayOfWeek = daysOfWeek.first()
        )
        val today = remember { LocalDate.now() }
        if (!calendarState.isScrollInProgress)
            viewModel.onEvent(CalendarEvent.MonthScroll(calendarState.firstVisibleMonth.yearMonth))

        Column {
            DaysOfWeekTitle(daysOfWeek = daysOfWeek)
            HorizontalCalendar(
                state = calendarState,
                dayContent = { Day(it, uiState.currentDate, today, infos[it.date] ?: emptyList()) }
            )
        }
    }

    @Composable
    fun DaysOfWeekTitle(daysOfWeek: List<DayOfWeek>) {
        Row(modifier = Modifier.fillMaxWidth()) {
            for (dayOfWeek in daysOfWeek) {
                val weekDayText = dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                    .replaceFirstChar { it.uppercaseChar() }
                Text(
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    text = weekDayText,
                    fontSize = 12.sp
                )
            }
        }
    }

    @Composable
    fun Day(
        day: CalendarDay,
        selectedDay: LocalDate,
        today: LocalDate,
        info: List<Pair<Date, Int>>
    ) {
        val textColorActive = getColor(android.R.attr.textColorPrimary)
        val textColorInactive = getColor(android.R.attr.textColorPrimaryInverse)
        val selectionColor = getColor(color = android.R.attr.colorPrimary).copy(alpha = 0.2f)
        val todayColor = getColor(android.R.attr.textColorPrimary)

        val c0 = colorResource(id = R.color.colorAccentLight)// R.color.colorAccent
        val c1 = colorResource(id = R.color.amountTransfer)
        val c2 = colorResource(id = R.color.amountPositive)
        val c3 = colorResource(id = R.color.amountNegative)
        val c = colorResource(id = R.color.colorPrimary)

        Box(
            modifier = Modifier
                .clickable {
                    if (day.position == DayPosition.MonthDate) viewModel.onEvent(
                        CalendarEvent.SelectDay(day.date)
                    )
                }
                .drawBehind {
                    val centers = listOf(4f, 12f, 20f)


                    val count = min(9, info.size)
                    for (i in 0 until count) {
                        val color = when (info[i].second) {
                            0 -> R.color.colorAccentLight// R.color.colorAccent
                            1 -> R.color.amountTransfer
                            2 -> R.color.amountPositive
                            3 -> R.color.amountNegative
                            else -> R.color.colorPrimary
                        }
                        drawPath(
                            path = Path().apply {
                                addOval(
                                    Rect(
                                        center = Offset(
                                            centers[i % 3],
                                            centers[i / 3]
                                        ),
                                        radius = 3f
                                    )
                                )
                            },
                            color = when (info[i].second) {
                                0 -> c0
                                1 -> c1
                                2 -> c2
                                3 -> c3
                                else -> c
                            }
                        )
                    }


                    val radius = this.size.minDimension / 2 - 1
                    if (selectedDay == day.date)
                        drawCircle(color = selectionColor, radius = radius)
                    else if (today == day.date)
                        drawCircle(
                            color = todayColor,
                            radius = radius,
                            style = Stroke(width = 1.dp.toPx())
                        )
                }
                .aspectRatio(1f), // This is important for square sizing!
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = day.date.dayOfMonth.toString(),
                color = if (day.position == DayPosition.OutDate || day.position == DayPosition.InDate) textColorInactive else textColorActive
            )
        }
    }

    @Composable
    fun getColor(color: Int): Color {
        return colorResource(LocalContext.current.getColorFromAttrs(color).resourceId)
    }

    private fun Context.getColorFromAttrs(attr: Int): TypedValue {
        return TypedValue().apply {
            theme.resolveAttribute(attr, this, true)
        }
    }

    @Preview
    @Composable
    fun CalendarPreview() {
        Calendar()
    }

    /*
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
                            val weekDayText = daysOfWeek[index].getDisplayName(
                                TextStyle.SHORT,
                                Locale.getDefault()
                            ).replaceFirstChar { it.uppercaseChar() }
                            tv.text = weekDayText
                        }
                }
            }
        }
        val selectionDrawable =
            ContextCompat.getDrawable(requireContext(), R.drawable.calendar_day_selected_background)
                ?.apply {
                    alpha = 80
                }
        val todayDrawable =
            ContextCompat.getDrawable(requireContext(), R.drawable.calendar_day_today_background)
        val today = LocalDate.now()
        selectedDate = today
        val textColorActive = binding.root.context.getResourceColor(android.R.attr.textColorPrimary)
        val textColorInactive =
            binding.root.context.getResourceColor(android.R.attr.textColorPrimaryInverse)
        binding.calendarView.dayBinder = object : MonthDayBinder<DayViewContainer> {
            override fun create(view: View): DayViewContainer = DayViewContainer(
                view
            ) { day ->
                if (selectedDate != day.date) {
                    val oldDate = selectedDate
                    selectedDate = day.date
                    binding.calendarView.notifyDateChanged(selectedDate!!)
                    oldDate?.let { d ->
                        binding.calendarView.notifyDateChanged(
                            d,
                            when {
                                d.month > day.date.month -> DayPosition.OutDate
                                d.month < day.date.month -> DayPosition.InDate
                                else -> DayPosition.MonthDate
                            }
                        )
                    }
                    CoroutineScope(Dispatchers.IO).launch {
                        val transactionsDate = Date.from(
                            day.date.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()
                        )
                        showTransactionsForDay(transactionsDate)
                    }
                }
            }

            override fun bind(container: DayViewContainer, data: CalendarDay) {
                container.day = data
                container.binding.calendarDayText.text = data.date.dayOfMonth.toString()

                container.binding.calendarDayText.setTextColor(
                    if (data.position == DayPosition.OutDate || data.position == DayPosition.InDate)
                        textColorInactive
                    else
                        textColorActive
                )

                container.binding.selection.background = when {
                    selectedDate == data.date -> selectionDrawable
                    today == data.date -> todayDrawable
                    else -> null
                }
//                if (selectedDate == data.date) {
//                    container.binding.calendarDayText.setTextColor(container.view.context.getResourceColor(android.R.attr.textColorPrimaryInverse))
//                    container.binding.selection.setBackgroundResource(R.drawable.calendar_day_selected_background)
//                    container.binding.selection.background = selectionDrawable
//                } else {
//                    container.binding.calendarDayText.setTextColor(container.view.context.getResourceColor(android.R.attr.textColorPrimary))
//                    container.binding.selection.background = null
//                }

                // Icons
                info[data.date]?.let {
                    getDrawable(it)?.let { src ->
                        container.binding.calendarDayImage.setImageDrawable(src)
                        container.binding.calendarDayImage.imageAlpha =
                            if (data.position == DayPosition.OutDate || data.position == DayPosition.InDate) 30 else 255
                        container.binding.calendarDayImage.visibility = View.VISIBLE
                    } ?: run {
                        container.binding.calendarDayImage.visibility = View.GONE
                    }
                } ?: run {
                    container.binding.calendarDayImage.visibility = View.GONE
                }
            }
        }

        binding.calendarView.monthScrollListener = { month ->
//            selectedDate?.let {
//                selectedDate = null
//                binding.calendarView.notifyDateChanged(it)
//            }
//            lifecycleScope.launch {
//                scheduledTransactionAdapter.setItems(emptyList(), false, requireContext())
//                transactionAdapter.submitData(PagingData.empty())
//            }
            binding.monthYearText.text =
                "${
                    month.yearMonth.month.getDisplayName(
                        TextStyle.FULL,
                        Locale.getDefault()
                    )
                } ${month.yearMonth.year}"
            CoroutineScope(Dispatchers.IO).launch {
                refreshEvents(month.yearMonth)
            }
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

            val date = selectedDate?.let {
                Date.from(it.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant())
            } ?: Date()
            addTransactionObserver.launch(date)
        }

        // Setting toolbar color programmatically
        binding.toolbar.setBackgroundColor(requireContext().systemPrimaryColor)

        CoroutineScope(Dispatchers.IO).launch {
            val date = LocalDate.now()
            CoroutineScope(Dispatchers.IO).launch {
                val transactionsDate = Date.from(
                    date.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()
                )
                showTransactionsForDay(transactionsDate)
            }
        }

        return binding.root
    }
     */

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
//        CoroutineScope(Dispatchers.IO).launch {
//            binding.calendarView.findFirstVisibleMonth()?.let {
//                refreshEvents(it.yearMonth)
//            }
//        }
//        CoroutineScope(Dispatchers.IO).launch {
//            binding.calendarView.notifyCalendarChanged()
//        }
    }

    private suspend fun refreshEvents(month: YearMonth) {
        val startDate = Date.from(
            month.atDay(1).minusDays(6).atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()
        )
        val endDate = Date.from(
            month.atDay(month.lengthOfMonth()).plusDays(6).atStartOfDay()
                .atZone(ZoneId.systemDefault()).toInstant()
        )
        Log.d("Calendar", "startDate=$startDate")
        Log.d("Calendar", "endDate=$endDate")


        val transactionQuery = SimpleSQLiteQuery(
            "SELECT * FROM `Transaction` WHERE date(Date)>=date(?) AND date(Date)<=date(?) ORDER BY Date",
            arrayOf(DateTypeConverter.toString(startDate), DateTypeConverter.toString(endDate))
        )
        val transactions = database.transactionDao.getTransactionsFlow(transactionQuery).first()
        val scheduledTransactionQuery = SimpleSQLiteQuery(
            "SELECT * FROM `ScheduledTransaction` WHERE date(NextPayDate)>=date(?) AND date(NextPayDate)<=date(?) AND Type<>0 ORDER BY NextPayDate",
            arrayOf(DateTypeConverter.toString(startDate), DateTypeConverter.toString(endDate))
        )
        val schedules =
            database.scheduledTransactionDao.getScheduleFlow(scheduledTransactionQuery).first()

        info.clear()
        val sg = schedules.groupBy {
            it.nextPayDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate().atStartOfDay()
                .toLocalDate()
        }
        val tg = transactions.groupBy {
            it.date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate().atStartOfDay()
                .toLocalDate()
        }
        (sg.keys + tg.keys).forEach {
            val sl = sg[it]?.map { x -> x.date to 0 } ?: emptyList()
            val tl = tg[it]?.map { x ->
                val key = when {
                    x.otherTransactionId != null -> 1
                    x.otherTransactionId == null && x.amount > BigDecimal.ZERO -> 2
                    x.otherTransactionId == null && x.amount <= BigDecimal.ZERO -> 3
                    else -> 4
                }
                x.date to key
            } ?: emptyList()
            info[it] = (sl + tl).sortedBy { x -> x.first }
        }
        withContext(Dispatchers.Main) {
//            _binding?.calendarView?.notifyCalendarChanged()
        }
    }

    private fun getDrawable(data: List<Pair<Date, Int>>): Drawable? {
        val count = min(9, data.size)
        val paths = ArrayList<VectorDrawableCreator.PathData>()
        for (i in 0 until count) {
            val color = when (data[i].second) {
                0 -> R.color.colorAccentLight// R.color.colorAccent
                1 -> R.color.amountTransfer
                2 -> R.color.amountPositive
                3 -> R.color.amountNegative
                else -> R.color.colorPrimary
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

    private fun getDot(row: Int, col: Int, color: Int): VectorDrawableCreator.PathData {
        val centers = listOf(4f, 12f, 20f)
        val data = "M${centers[col] - 3},${centers[row]}a3,3 0 1,0 6,0a3,3 0 1,0 -6,0"
        return VectorDrawableCreator.PathData(data, color)
    }

    private suspend fun showTransactionsForDay(selectedDate: Date) {
        if (::job.isInitialized)
            job.cancel()
        job = Job()

        val preserveDecimals = PreferencesHelper.getPreserveDecimals(requireContext())
        CoroutineScope(Dispatchers.IO + job).launch {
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

        CoroutineScope(Dispatchers.IO + job).launch {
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
