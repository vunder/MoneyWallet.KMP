package ru.alexeystarchikov.moneywallet.calendar

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.activityViewModels
import com.kizitonwose.calendar.compose.rememberCalendarState
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.calendar.domain.TransactionsCollection
import ru.alexeystarchikov.moneywallet.calendar.presentation.CalendarContent
import ru.alexeystarchikov.moneywallet.calendar.presentation.CalendarToolbar
import ru.alexeystarchikov.moneywallet.calendar.presentation.DaysOfWeekTitle
import ru.alexeystarchikov.moneywallet.calendar.presentation.TransactionsForDay
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.presentation.dialogs.NoAccountsDialog
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.Date
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class CalendarViewFragment : ComposableFragmentBase() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    private val viewModel: CalendarViewModel by activityViewModels()
    private val addScheduledTransactionObserver =
        registerForActivityResult(ScheduleAddActivityContract()) {}
    private val editScheduledTransactionObserver =
        registerForActivityResult(ScheduleEditActivityContract()) {}
    private val addTransactionObserver =
        registerForActivityResult(TransactionAddActivityContract()) {}
    private val editTransactionObserver =
        registerForActivityResult(TransactionEditActivityContract()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel.onEvent(CalendarEvent.SelectDay(LocalDate.now()))
    }

    @Composable
    override fun ComposableContent() {
        val currentMonth = remember { YearMonth.now() }
        val startMonth = remember { YearMonth.of(2000, 1) } // Adjust as needed
        val endMonth = remember { currentMonth.plusMonths(100) } // Adjust as needed

        val calendarState = rememberCalendarState(
            startMonth = startMonth,
            endMonth = endMonth,
            firstVisibleMonth = currentMonth
        )

        var openAlertDialogState by remember { mutableStateOf(false) }
        var currentDate by remember { mutableStateOf(LocalDate.now()) }

        if (openAlertDialogState)
            NoAccountsDialog { openAlertDialogState = false }

        Scaffold(
            topBar = { CalendarToolbar(calendarState = calendarState) },
            floatingActionButton = {
                FloatingActionButton(onClick = {
                    if (!database.accountDao.hasItems()) {
                        openAlertDialogState = true
                    } else {
                        val date = Date.from(
                            currentDate.atTime(LocalTime.now()).atZone(ZoneId.systemDefault())
                                .toInstant()
                        )
                        addTransactionObserver.launch(date)
                    }
                }) {
                    Icon(Icons.Filled.Add, "")
                }
            }
        ) { innerPaddings ->
            Column(modifier = Modifier.padding(innerPaddings)) {
                DaysOfWeekTitle()
                CalendarContent(
                    calendarState = calendarState,
                    infos = viewModel.infos.collectAsState(emptyMap()),
                    onMonthChange = { viewModel.onEvent(CalendarEvent.MonthScroll(it)) },
                    onSelectedDateChange = {
                        currentDate = it
                        viewModel.onEvent(CalendarEvent.SelectDay(it))
                    }
                )
                TransactionsForDay(
                    collection = viewModel.listOfTransactionsCollections.collectAsState(
                        TransactionsCollection()
                    ),
                    onEditTransaction = { editTransactionObserver.launch(it) },
                    onEditScheduledTransaction = { editScheduledTransactionObserver.launch(it) }
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        addTransactionObserver.unregister()
        editTransactionObserver.unregister()
        addScheduledTransactionObserver.unregister()
        editScheduledTransactionObserver.unregister()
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
