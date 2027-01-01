package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.kizitonwose.calendar.compose.CalendarState
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.kizitonwose.calendar.core.minusMonths
import com.kizitonwose.calendar.core.plusMonths
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_add_24
import moneywallet.composeapp.generated.resources.baseline_filter_alt_24
import moneywallet.composeapp.generated.resources.baseline_today_24
import moneywallet.composeapp.generated.resources.calendar_back
import moneywallet.composeapp.generated.resources.calendar_filter
import moneywallet.composeapp.generated.resources.calendar_filter_active
import moneywallet.composeapp.generated.resources.calendar_go_to_today
import moneywallet.composeapp.generated.resources.calendar_view_title
import moneywallet.composeapp.generated.resources.dashboard_add_transaction
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.calendar.CalendarEvent
import ru.alexeystarchikov.moneywallet.calendar.application.CalendarViewModel
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarRow
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.FabClearance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.ScreenPadding
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.ScheduleActions
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.ScheduleDetailsSheet
import ru.alexeystarchikov.moneywallet.presentation.BackNavigationButton
import ru.alexeystarchikov.moneywallet.presentation.LocalDateSaver
import ru.alexeystarchikov.moneywallet.presentation.dialogs.NoAccountsDialog
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import kotlin.uuid.Uuid

private val FirstMonth = YearMonth(2000, 1)
private const val MONTHS_AHEAD = 100

/** The day's list is next to the calendar when the window is at least this wide */
private val MinTwoPanesWidth = 600.dp

/** Payments are named in the day cells when there is this much room for the calendar */
private val MinNamesCalendarWidth = 600.dp
private val MinNamesHeight = 600.dp

@Composable
internal fun CalendarScreen(
    viewModel: CalendarViewModel,
    scheduleActions: ScheduleActions,
    onAddTransaction: (LocalDate) -> Unit,
    onEditTransaction: (Uuid) -> Unit,
    onGoBack: () -> Unit,
    firstDayOfWeek: Int = currentPlatform.firstDayOfWeek
) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val today by viewModel.today.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val loadedState by viewModel.state.collectAsState()
    val state = loadedState?.takeIf { it.month == selectedDate.yearMonth }

    val lastMonth = remember { today.yearMonth.plusMonths(MONTHS_AHEAD) }
    val calendarState = rememberCalendarState(
        startMonth = FirstMonth,
        endMonth = lastMonth,
        firstVisibleMonth = selectedDate.yearMonth,
        firstDayOfWeek = DayOfWeek(firstDayOfWeek)
    )
    MonthSynchronization(viewModel, calendarState)

    // ON_START, not first composition: the app may be resumed on another day without recomposing
    LifecycleStartEffect(Unit) {
        viewModel.onEvent(CalendarEvent.Refresh)
        onStopOrDispose {}
    }

    var isNoAccountsDialogOpen by remember { mutableStateOf(false) }
    if (isNoAccountsDialogOpen)
        NoAccountsDialog { isNoAccountsDialogOpen = false }

    var isMonthPickerOpen by rememberSaveable { mutableStateOf(false) }
    if (isMonthPickerOpen)
        MonthPickerDialog(
            selected = selectedDate.yearMonth,
            first = FirstMonth,
            last = lastMonth,
            onSelect = { viewModel.onEvent(CalendarEvent.SelectMonth(it)) },
            onDismiss = { isMonthPickerOpen = false }
        )

    var isFilterOpen by remember { mutableStateOf(false) }
    if (isFilterOpen)
        CalendarFilterSheet(
            filter = filter,
            accounts = accounts.orEmpty(),
            onApply = { viewModel.onEvent(CalendarEvent.ApplyFilter(it)) },
            onDismiss = { isFilterOpen = false }
        )

    var openRow by remember { mutableStateOf<CalendarRow?>(null) }
    openRow?.let { ScheduleDetailsSheet(it.row, today, scheduleActions, onDismiss = { openRow = null }) }

    Scaffold(
        modifier = Modifier.imePadding(), // for iOS
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        topBar = {
            CalendarTopBar(
                isFilterActive = filter.isActive,
                onToday = { viewModel.onEvent(CalendarEvent.SelectToday) },
                onFilter = { isFilterOpen = true },
                onGoBack = onGoBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                if (accounts?.isEmpty() == true) isNoAccountsDialogOpen = true
                else onAddTransaction(selectedDate)
            }) {
                Icon(
                    painterResource(Res.drawable.baseline_add_24),
                    contentDescription = stringResource(Res.string.dashboard_add_transaction)
                )
            }
        }
    ) { innerPaddings ->
        BoxWithConstraints(Modifier.padding(innerPaddings).fillMaxSize()) {
            val isTwoPanes = maxWidth >= MinTwoPanesWidth
            val wideCalendarWidth = (maxWidth - ScreenPadding * 3) * 2 / 3
            val areNamesShown = isTwoPanes && wideCalendarWidth >= MinNamesCalendarWidth && maxHeight >= MinNamesHeight

            val summary = @Composable { modifier: Modifier ->
                CalendarSummaryHeader(
                    summary = state?.summary,
                    monthTitle = selectedDate.yearMonth.takeIf { it != today.yearMonth }?.title(),
                    modifier = modifier
                )
            }
            val calendar = @Composable {
                CalendarCard(
                    calendarState = calendarState,
                    days = state?.days.orEmpty(),
                    selectedDate = selectedDate,
                    today = today,
                    areNamesShown = areNamesShown,
                    onSelectDay = { viewModel.onEvent(CalendarEvent.SelectDay(it)) },
                    onSelectMonth = { viewModel.onEvent(CalendarEvent.SelectMonth(it)) },
                    onChooseMonth = { isMonthPickerOpen = true }
                )
            }
            val listState = rememberLazyListState()
            val list = @Composable { modifier: Modifier, padding: PaddingValues, withCalendar: Boolean ->
                LazyColumn(modifier.testTag("calendar-list"), state = listState, contentPadding = padding) {
                    item(key = "summary") { summary(Modifier.padding(bottom = 12.dp)) }
                    if (withCalendar) item(key = "calendar") { calendar() }
                    calendarDayList(
                        date = selectedDate,
                        today = today,
                        day = state?.days?.get(selectedDate),
                        isLoading = state == null,
                        onPlannedClick = { openRow = it },
                        onDoneClick = { onEditTransaction(it.row.model.id) }
                    )
                }
            }

            if (isTwoPanes) {
                LaunchedEffect(selectedDate) { listState.scrollToItem(0) }
                Row(
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                    horizontalArrangement = Arrangement.spacedBy(ScreenPadding)
                ) {
                    Column(
                        Modifier
                            .weight(if (areNamesShown) 2f else 1f)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = ScreenPadding)
                    ) { calendar() }
                    list(
                        Modifier.weight(1f).fillMaxHeight(),
                        PaddingValues(top = ScreenPadding, bottom = FabClearance),
                        false
                    )
                }
            } else {
                list(
                    Modifier.fillMaxSize(),
                    PaddingValues(
                        start = ScreenPadding,
                        top = ScreenPadding,
                        end = ScreenPadding,
                        bottom = FabClearance
                    ),
                    true
                )
            }
        }
    }
}

/**
 * The view model knows the selected day, and [calendarState] shows its month: a swipe selects a day of the new month,
 * and a day selected in another way scrolls to its month. The day is also saved for the time when the process is stopped.
 */
@Composable
private fun MonthSynchronization(viewModel: CalendarViewModel, calendarState: CalendarState) {
    var savedDate by rememberSaveable(stateSaver = LocalDateSaver) { mutableStateOf(viewModel.selectedDate.value) }
    // Months on the way to this one are not selected
    var targetMonth by remember { mutableStateOf<YearMonth?>(null) }

    LaunchedEffect(viewModel, calendarState) {
        viewModel.onEvent(CalendarEvent.SelectDay(savedDate))
        launch { viewModel.selectedDate.collect { savedDate = it } }
        launch {
            viewModel.selectedDate.map { it.yearMonth }.distinctUntilChanged().collectLatest { month ->
                targetMonth = month
                try {
                    calendarState.showMonth(month)
                } catch (_: CancellationException) {
                    // Either there is a newer month, or the user has started to swipe
                    currentCoroutineContext().ensureActive()
                }
                targetMonth = null
            }
        }
        // The same month again when a swipe interrupts the way to another one
        snapshotFlow {
            calendarState.firstVisibleMonth.yearMonth.takeIf { targetMonth == null && !calendarState.isScrollInProgress }
        }
            .filterNotNull()
            .collect { viewModel.onEvent(CalendarEvent.SelectMonth(it)) }
    }
}

private suspend fun CalendarState.showMonth(month: YearMonth) {
    val visible = firstVisibleMonth.yearMonth
    when (month) {
        visible -> if (isScrollInProgress) scrollToMonth(month)
        visible.plusMonths(1), visible.minusMonths(1) -> animateScrollToMonth(month)
        else -> scrollToMonth(month)
    }
}

@Composable
private fun CalendarTopBar(
    isFilterActive: Boolean,
    onToday: () -> Unit,
    onFilter: () -> Unit,
    onGoBack: () -> Unit
) {
    TopAppBar(
        title = { Text(stringResource(Res.string.calendar_view_title)) },
        colors = topAppBarColorsDefault(),
        navigationIcon = {
            BackNavigationButton(contentDescription = stringResource(Res.string.calendar_back), onClick = onGoBack)
        },
        actions = {
            IconButton(onClick = onToday) {
                Icon(
                    painterResource(Res.drawable.baseline_today_24),
                    contentDescription = stringResource(Res.string.calendar_go_to_today)
                )
            }
            IconButton(onClick = onFilter) {
                BadgedBox(badge = { if (isFilterActive) Badge() }) {
                    Icon(
                        painterResource(Res.drawable.baseline_filter_alt_24),
                        contentDescription = stringResource(
                            if (isFilterActive) Res.string.calendar_filter_active else Res.string.calendar_filter
                        )
                    )
                }
            }
        }
    )
}
