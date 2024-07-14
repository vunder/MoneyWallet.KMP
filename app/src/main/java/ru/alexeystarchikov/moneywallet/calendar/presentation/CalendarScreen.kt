package ru.alexeystarchikov.moneywallet.calendar.presentation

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
import com.kizitonwose.calendar.compose.rememberCalendarState
import ru.alexeystarchikov.moneywallet.calendar.CalendarEvent
import ru.alexeystarchikov.moneywallet.calendar.application.CalendarViewModel
import ru.alexeystarchikov.moneywallet.calendar.domain.TransactionsCollection
import ru.alexeystarchikov.moneywallet.presentation.dialogs.NoAccountsDialog
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.Date
import java.util.UUID

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onAddTransaction: (Date) -> Unit,
    onEditTransaction: (UUID) -> Unit,
    onEditScheduledTransaction: (UUID) -> Unit,
) {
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
                if (viewModel.noAccounts()) {
                    openAlertDialogState = true
                } else {
                    val date = Date.from(
                        currentDate.atTime(LocalTime.now()).atZone(ZoneId.systemDefault())
                            .toInstant()
                    )
                    onAddTransaction(date)
                }
            }) {
                Icon(Icons.Filled.Add, "")
            }
        }
    ) { innerPaddings ->
        val infos = viewModel.infos.collectAsState(emptyMap())
        val collection =
            viewModel.listOfTransactionsCollections.collectAsState(TransactionsCollection())

        Column(modifier = Modifier.padding(innerPaddings)) {
            DaysOfWeekTitle()
            CalendarContent(
                calendarState = calendarState,
                infos = infos,
                onMonthChange = { viewModel.onEvent(CalendarEvent.MonthScroll(it)) },
                onSelectedDateChange = {
                    currentDate = it
                    viewModel.onEvent(CalendarEvent.SelectDay(it))
                }
            )
            TransactionsForDay(
                collection = collection,
                onEditTransaction = onEditTransaction,
                onEditScheduledTransaction = onEditScheduledTransaction
            )
        }
    }
}