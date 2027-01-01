package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.kizitonwose.calendar.core.now
import com.kizitonwose.calendar.core.plusMonths
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_add_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.calendar.CalendarEvent
import ru.alexeystarchikov.moneywallet.calendar.application.CalendarViewModel
import ru.alexeystarchikov.moneywallet.calendar.domain.TransactionsCollection
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.presentation.LocalDateSaver
import ru.alexeystarchikov.moneywallet.presentation.dialogs.NoAccountsDialog
import ru.alexeystarchikov.moneywallet.util.DeviceConfiguration
import kotlin.uuid.Uuid

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onAddTransaction: (LocalDate) -> Unit,
    onEditTransaction: (Uuid) -> Unit,
    onEditScheduledTransaction: (Uuid) -> Unit,
    onGoBack: () -> Unit,
    firstDayOfWeek: Int = currentPlatform.firstDayOfWeek
) {
    val currentMonth = remember { YearMonth.now() }
    val startMonth = remember { YearMonth(2000, 1) } // Adjust as needed
    val endMonth = remember { currentMonth.plusMonths(100) } // Adjust as needed

    val calendarState = rememberCalendarState(
        startMonth = startMonth,
        endMonth = endMonth,
        firstVisibleMonth = currentMonth,
        firstDayOfWeek = DayOfWeek(firstDayOfWeek)
    )

    var openAlertDialogState by remember { mutableStateOf(false) }
    var currentDate by rememberSaveable(
        stateSaver = LocalDateSaver
    ) { mutableStateOf(currentLocalDateTime().date) }
    var today by remember { mutableStateOf(currentLocalDateTime().date) }
    // ON_START, not first composition: the app may be resumed on another day without recomposing
    LifecycleStartEffect(Unit) {
        today = currentLocalDateTime().date
        onStopOrDispose {}
    }

    if (openAlertDialogState)
        NoAccountsDialog { openAlertDialogState = false }

    Scaffold(
        modifier = Modifier.imePadding(), // for iOS
        topBar = {
            CalendarToolbar(
                calendarState = calendarState,
                onGoBack = onGoBack
            )
        },
        floatingActionButton = {
            val noAccount = viewModel.noAccountsFlow.collectAsState(initial = false)
            FloatingActionButton(onClick = {
                if (noAccount.value) {
                    openAlertDialogState = true
                } else {
                    onAddTransaction(currentDate)
                }
            }) {
                Icon(painterResource(Res.drawable.baseline_add_24), "")
            }
        }
    ) { innerPaddings ->
        val infos = viewModel.infos.collectAsState(emptyMap())
        val collection =
            viewModel.listOfTransactionsCollections.collectAsState(TransactionsCollection())

        val screenModifier = Modifier.padding(innerPaddings)
        val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
        val deviceConfiguration = DeviceConfiguration.fromWindowSizeClass(windowSizeClass)
        if (
            deviceConfiguration == DeviceConfiguration.MOBILE_LANDSCAPE
            || deviceConfiguration == DeviceConfiguration.TABLET_LANDSCAPE
            || deviceConfiguration == DeviceConfiguration.DESKTOP
        ) {
            Row(modifier = screenModifier) {
                Column(modifier = Modifier.weight(0.5f)) {
                    DaysOfWeekTitle(
                        modifier = Modifier.fillMaxWidth(),
                        firstDayOfWeek = calendarState.firstDayOfWeek
                    )
                    CalendarContent(
                        modifier = Modifier.fillMaxWidth(),
                        calendarState = calendarState,
                        infos = infos,
                        onMonthChange = { viewModel.onEvent(CalendarEvent.MonthScroll(it)) },
                        onSelectedDateChange = {
                            currentDate = it
                            viewModel.onEvent(CalendarEvent.SelectDay(it))
                        }
                    )
                }
                VerticalDivider(modifier = Modifier.fillMaxHeight().padding(horizontal = 4.dp))
                TransactionsForDay(
                    modifier = Modifier.weight(0.5f),
                    collection = collection,
                    today = today,
                    onEditTransaction = onEditTransaction,
                    onEditScheduledTransaction = onEditScheduledTransaction
                )
            }
        } else {
            Column(modifier = screenModifier) {
                DaysOfWeekTitle(
                    modifier = Modifier.fillMaxWidth(),
                    firstDayOfWeek = calendarState.firstDayOfWeek
                )
                CalendarContent(
                    modifier = Modifier.fillMaxWidth(),
                    calendarState = calendarState,
                    infos = infos,
                    onMonthChange = { viewModel.onEvent(CalendarEvent.MonthScroll(it)) },
                    onSelectedDateChange = {
                        currentDate = it
                        viewModel.onEvent(CalendarEvent.SelectDay(it))
                    }
                )
                HorizontalDivider(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
                TransactionsForDay(
                    modifier = Modifier.fillMaxWidth(),
                    collection = collection,
                    today = today,
                    onEditTransaction = onEditTransaction,
                    onEditScheduledTransaction = onEditScheduledTransaction
                )
            }
        }
    }
}
