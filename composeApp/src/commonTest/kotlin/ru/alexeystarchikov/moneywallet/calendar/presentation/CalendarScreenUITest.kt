package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.room3.RoomRawQuery
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_edit
import moneywallet.composeapp.generated.resources.calendar_done
import moneywallet.composeapp.generated.resources.calendar_filter
import moneywallet.composeapp.generated.resources.calendar_filter_active
import moneywallet.composeapp.generated.resources.calendar_filter_apply
import moneywallet.composeapp.generated.resources.calendar_filter_reset
import moneywallet.composeapp.generated.resources.calendar_go_to_today
import moneywallet.composeapp.generated.resources.calendar_more
import moneywallet.composeapp.generated.resources.calendar_next_month
import moneywallet.composeapp.generated.resources.calendar_next_year
import moneywallet.composeapp.generated.resources.calendar_no_payments
import moneywallet.composeapp.generated.resources.calendar_planned
import moneywallet.composeapp.generated.resources.dashboard_add_transaction
import moneywallet.composeapp.generated.resources.dashboard_overdue
import moneywallet.composeapp.generated.resources.schedule_execute
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.calendar.application.CalendarViewModel
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarFilter
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdue
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.ScheduleActions
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class CalendarScreenUITest {
    private val owner = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this)
    }
    private val today = LocalDate(2026, 12, 15)
    private val currency = Currency(id = Uuid.random(), suffix = "", isMain = true)
    private val calls = mutableListOf<String>()
    private val transactions = mutableListOf<TransactionDetails>()
    private val schedules = mutableListOf<ScheduleDetails>()
    private var texts = emptyMap<StringResource, String>()
    private var oneMore = ""

    private fun done(day: Int, amount: Int, category: String) {
        transactions += TransactionDetails(
            transaction = Transaction(
                id = Uuid.random(),
                date = LocalDateTime(2026, 12, day, 0, 0),
                amount = BigDecimal.fromInt(amount)
            ),
            categoryName = category,
            currencyId = currency.id,
            currency = currency
        )
    }

    private fun weekly(day: Int, amount: Int, category: String) {
        schedules += ScheduleDetails(
            transaction = ScheduledTransaction(
                id = Uuid.random(),
                type = ScheduleType.EveryWeek,
                date = LocalDateTime(2026, 12, day, 0, 0),
                nextPayDate = LocalDateTime(2026, 12, day, 0, 0),
                amount = BigDecimal.fromInt(amount)
            ),
            categoryName = category,
            currencyID = currency.id,
            currency = currency
        )
    }

    private fun createViewModel(filter: CalendarFilter = CalendarFilter()): CalendarViewModel {
        val accountDaoMock = mock<AccountDao> {
            every { all } returns flowOf(listOf(Account(id = Uuid.random(), name = "Checking")))
        }
        val currencyDaoMock = mock<CurrencyDao> { every { observeAll() } returns flowOf(listOf(currency)) }
        return CalendarViewModel(
            initialFilter = filter,
            database = mock<IMoneyWalletDatabase> {
                every { accountRepo } returns AccountRepository(accountDaoMock)
                every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
                every { currencyRateDao } returns mock {
                    every { latestRates() } returns flowOf(emptyList())
                    every { actualRates(any()) } returns flowOf(emptyList())
                }
                every { scheduledTransactionDao } returns mock { every { getProjectionFlow() } returns flowOf(schedules) }
                every { historyScheduledTransactionDao } returns mock { every { getLastHistory(any()) } returns flowOf(null) }
                every { transactionDao } returns mock {
                    every { getTransactionsDetailsList(any<RoomRawQuery>()) } returns flowOf(transactions)
                }
            },
            preferenceAccessor = mock {
                every { dateFormatFlow } returns flowOf("dd.MM")
                every { timeFormat } returns "HH:mm"
                every { showTimeFlow } returns flowOf(false)
                every { preserveDecimalsFlow } returns flowOf(false)
                every { transactionTemplateFieldsFlow } returns flowOf(TransactionTemplateFields.all)
            },
            memoProcessor = mock(MockMode.autofill),
            overdueCalculator = mock { every { invoke(any(), any()) } returns ScheduleOverdue.Today },
            timeService = mock { every { getLocalDate() } returns today },
            platform = mock {
                every { formatNumber(any<Double>(), any()) } calls { (value: Double, _: Int?) ->
                    value.toString().removeSuffix(".0")
                }
            }
        )
    }

    private val actions = ScheduleActions(
        onExecute = { calls += "execute" },
        onPostpone = {},
        onSkip = {},
        onEditAndExecute = {},
        onEdit = { calls += "editSchedule" },
        onDuplicate = {},
        onHistory = {},
        onDelete = {}
    )

    private var isShown by mutableStateOf(true)

    /** A phone by default. Each time the screen is shown again it has a new view model, as after the process was stopped */
    private fun ComposeUiTest.setCalendar(
        firstDayOfWeek: Int = 1,
        filter: CalendarFilter = CalendarFilter(),
        size: DpSize? = DpSize(400.dp, 760.dp)
    ) {
        owner.lifecycle.currentState = Lifecycle.State.RESUMED
        setContent {
            texts = listOf(
                Res.string.budget_edit, Res.string.calendar_done, Res.string.calendar_filter,
                Res.string.calendar_filter_active, Res.string.calendar_filter_apply, Res.string.calendar_filter_reset,
                Res.string.calendar_go_to_today, Res.string.calendar_next_month, Res.string.calendar_next_year,
                Res.string.calendar_no_payments, Res.string.calendar_planned, Res.string.dashboard_add_transaction,
                Res.string.dashboard_overdue, Res.string.schedule_execute
            ).associateWith { stringResource(it) }
            oneMore = stringResource(Res.string.calendar_more, 1)
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                val holder = rememberSaveableStateHolder()
                if (isShown) holder.SaveableStateProvider("calendar") {
                    val viewModel = remember { createViewModel(filter) }
                    Box(if (size != null) Modifier.requiredSize(size) else Modifier) {
                        CalendarScreen(
                            viewModel = viewModel,
                            scheduleActions = actions,
                            onAddTransaction = { calls += "add $it" },
                            onEditTransaction = { calls += "edit" },
                            onGoBack = {},
                            firstDayOfWeek = firstDayOfWeek
                        )
                    }
                }
            }
        }
        waitForSummary()
    }

    // The state is calculated on a background thread
    private fun ComposeUiTest.waitForSummary() = waitUntil(timeoutMillis = 5_000) {
        onAllNodesWithText(texts.getValue(Res.string.calendar_no_payments)).fetchSemanticsNodes().isNotEmpty() ||
            onAllNodesWithText(texts.getValue(Res.string.calendar_planned)).fetchSemanticsNodes().size > 1 ||
            onAllNodesWithText(texts.getValue(Res.string.calendar_done)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun ComposeUiTest.click(description: StringResource) {
        onNodeWithContentDescription(texts.getValue(description)).performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.clickDay(day: Int) {
        onNode(hasText(day.toString()) and hasContentDescription("$day ", substring = true)).performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.assertDayAdded(date: String) {
        click(Res.string.dashboard_add_transaction)
        assertEquals("add $date", calls.last())
    }

    @Test
    fun `each date is under its weekday when the week starts on Monday`() = runComposeUiTest {
        setCalendar(firstDayOfWeek = 1)

        assertDatesAreUnderTheirWeekdays(firstWeekday = 0)
    }

    @Test
    fun `each date is under its weekday when the week starts on Sunday`() = runComposeUiTest {
        setCalendar(firstDayOfWeek = 7)

        assertDatesAreUnderTheirWeekdays(firstWeekday = 6)
    }

    /** [firstWeekday] is an index in the Monday-first names. */
    private fun ComposeUiTest.assertDatesAreUnderTheirWeekdays(firstWeekday: Int) {
        val names = currentPlatform.getShortWeekNames()
        assertEquals(names[firstWeekday], names.minBy { centerOf(it) }, "First weekday label")

        for (day in 14..20) {
            val weekday = names[LocalDate(2026, 12, day).dayOfWeek.ordinal]
            assertEquals(centerOf(weekday), centerOf(day.toString()), 2f, "$day is $weekday")
        }
    }

    private fun ComposeUiTest.centerOf(text: String): Float =
        onNodeWithText(text).fetchSemanticsNode().boundsInRoot.center.x

    @Test
    fun `screen readers get the payments and the total and the marks of a day`() = runComposeUiTest {
        weekly(10, -120, "Food:Groceries")
        done(10, -30, "Taxi")
        setCalendar()

        val overdue = texts.getValue(Res.string.dashboard_overdue)
        val planned = texts.getValue(Res.string.calendar_planned)
        fun day(vararg parts: String) =
            parts.map { hasContentDescription(it, substring = true) }.reduce { a, b -> a and b }
        onNode(day("10 ", "2 ", "-150", overdue)).assertExists()
        onNode(day("17 ", "1 ", "-120", planned)).assertExists()
        onNode(day("16 ", texts.getValue(Res.string.calendar_no_payments))).assertExists()
    }

    @Test
    fun `today is selected and has no payments`() = runComposeUiTest {
        setCalendar()

        onNode(hasText("15") and hasContentDescription("15 ", substring = true)).assertIsSelected()
        assertDayAdded("2026-12-15")
    }

    @Test
    fun `the next month selects its first day for the list and the add button`() = runComposeUiTest {
        weekly(18, -120, "Food:Groceries")
        setCalendar()

        click(Res.string.calendar_next_month)

        assertDayAdded("2027-01-01")
        // 1 January is two weeks after 18 December
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Food:Groceries").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun `quick clicks on the arrow do not lose a month`() = runComposeUiTest {
        setCalendar()

        mainClock.autoAdvance = false
        repeat(3) {
            onNodeWithContentDescription(texts.getValue(Res.string.calendar_next_month)).performClick()
            mainClock.advanceTimeBy(50)
        }
        mainClock.autoAdvance = true
        waitForIdle()

        assertDayAdded("2027-03-01")
    }

    @Test
    fun `a swipe changes the month and the button goes back to today`() = runComposeUiTest {
        setCalendar()

        onNode(hasText("16") and hasContentDescription("16 ", substring = true))
            .performTouchInput { swipeLeft(startX = right, endX = right - 340.dp.toPx(), durationMillis = 100) }
        waitForIdle()
        assertDayAdded("2027-01-01")

        click(Res.string.calendar_go_to_today)
        assertDayAdded("2026-12-15")
    }

    @Test
    fun `a swipe back during the animation of an arrow selects the shown month`() = runComposeUiTest {
        setCalendar()

        mainClock.autoAdvance = false
        onNodeWithContentDescription(texts.getValue(Res.string.calendar_next_month)).performClick()
        mainClock.advanceTimeBy(100)
        onNodeWithTag("calendar-list").performTouchInput {
            swipeRight(startX = left + 40.dp.toPx(), endX = right - 20.dp.toPx(), durationMillis = 100)
        }
        mainClock.autoAdvance = true
        waitForIdle()

        // The cell of December, not of January
        onNode(hasText("15") and isSelected()).assertIsDisplayed()
        onNodeWithText("${currentPlatform.getMonthNames()[11]} 2026").assertIsDisplayed()
        assertDayAdded("2026-12-15")
    }

    @Test
    fun `the list is next to the calendar on a tablet in portrait`() = runComposeUiTest {
        setCalendar(size = DpSize(800.dp, 1280.dp))

        val calendar = onNode(hasText("15") and hasContentDescription("15 ", substring = true))
        val list = onNodeWithTag("calendar-list")
        assertTrue(calendar.fetchSemanticsNode().boundsInRoot.right < list.fetchSemanticsNode().boundsInRoot.left)
    }

    @Test
    fun `a distant month is picked by its name`() = runComposeUiTest {
        setCalendar()
        val names = currentPlatform.getMonthNames()

        onNodeWithText("${names[11]} 2026").performClick()
        click(Res.string.calendar_next_year)
        onNodeWithContentDescription("${names[2]} 2027").performClick()
        waitForIdle()

        onNode(hasText("${names[2]} 2027") and hasClickAction()).assertIsDisplayed()
        assertDayAdded("2027-03-01")
    }

    @Test
    fun `the selected day is restored`() = runComposeUiTest {
        setCalendar()
        click(Res.string.calendar_next_month)
        clickDay(20)

        isShown = false
        waitForIdle()
        isShown = true
        waitForIdle()

        assertDayAdded("2027-01-20")
        onNode(hasText("20") and hasContentDescription("20 ", substring = true)).assertIsSelected()
    }

    @Test
    fun `a later occurrence can be only edited`() = runComposeUiTest {
        weekly(15, -120, "Food:Groceries")
        setCalendar()

        openPayment()
        inSheet(Res.string.schedule_execute).assertExists()
        inSheet(Res.string.budget_edit).performClick()
        waitForIdle()

        clickDay(22)
        openPayment()
        inSheet(Res.string.schedule_execute).assertDoesNotExist()
        inSheet(Res.string.budget_edit).performClick()
        waitForIdle()
        assertEquals(listOf("editSchedule", "editSchedule"), calls)
    }

    private fun ComposeUiTest.openPayment() {
        onNodeWithTag("calendar-list").performScrollToNode(hasText("Food:Groceries"))
        onNodeWithText("Food:Groceries").performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.inSheet(text: StringResource) =
        onNode(hasText(texts.getValue(text)) and hasAnyAncestor(hasTestTag("schedule-sheet")))

    @Test
    fun `a completed payment opens the editor`() = runComposeUiTest {
        done(15, -42, "Food:Groceries")
        setCalendar()

        openPayment()

        assertEquals(listOf("edit"), calls)
    }

    @Test
    fun `the filter hides completed payments until it is reset`() = runComposeUiTest {
        done(15, -42, "Food:Groceries")
        setCalendar()

        click(Res.string.calendar_filter)
        onNode(hasText(texts.getValue(Res.string.calendar_done)) and hasAnyAncestor(hasTestTag("calendar-filter")))
            .performClick()
        onNodeWithText(texts.getValue(Res.string.calendar_filter_apply)).performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Food:Groceries").fetchSemanticsNodes().isEmpty() }

        click(Res.string.calendar_filter_active)
        onNodeWithText(texts.getValue(Res.string.calendar_filter_reset)).performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Food:Groceries").fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithContentDescription(texts.getValue(Res.string.calendar_filter_active)).assertCountEquals(0)
    }

    @Test
    fun `wide windows name two payments of a day`() = runComposeUiTest {
        weekly(17, -120, "Food:Groceries")
        done(17, -5, "Coffee")
        done(17, -8, "Taxi")
        setCalendar(size = null)

        onAllNodesWithText("Groceries").assertCountEquals(3)
        onNodeWithText("Coffee").assertIsDisplayed()
        onNodeWithText(oneMore).assertIsDisplayed()
        onAllNodesWithText("Taxi").assertCountEquals(0)
    }
}
