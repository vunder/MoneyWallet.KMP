package ru.alexeystarchikov.moneywallet.calendar.application

import androidx.room3.RoomRawQuery
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.YearMonth
import ru.alexeystarchikov.moneywallet.calendar.CalendarEvent
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarFilter
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarUiState
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdue
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class CalendarViewModelUnitTest {
    private val main = Currency(id = Uuid.random(), suffix = "", isMain = true)
    private val foreign = Currency(id = Uuid.random(), suffix = "")
    private var today = LocalDate(2026, 12, 15)
    private val transactions = mutableListOf<TransactionDetails>()
    private val schedules = mutableListOf<ScheduleDetails>()
    private var fields = TransactionTemplateFields.all
    private lateinit var timeServiceMock: TimeService

    @BeforeTest
    fun setup() {
        timeServiceMock = mock { every { getLocalDate() } calls { today } }
    }

    private fun createSut(filter: CalendarFilter = CalendarFilter()): CalendarViewModel {
        val accountDaoMock = mock<AccountDao> { every { all } returns flowOf(emptyList()) }
        val currencyDaoMock = mock<CurrencyDao> { every { observeAll() } returns flowOf(listOf(main, foreign)) }
        return CalendarViewModel(
            initialFilter = filter,
            database = mock<IMoneyWalletDatabase> {
                every { accountRepo } returns AccountRepository(accountDaoMock)
                every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
                every { currencyRateDao } returns mock {
                    every { latestRates() } returns flowOf(listOf(CurrencyRate(parentCurrencyId = foreign.id, rate = 3.0)))
                    every { actualRates(any()) } returns flowOf(listOf(CurrencyRate(parentCurrencyId = foreign.id, rate = 2.0)))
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
                every { transactionTemplateFieldsFlow } returns flowOf(fields)
            },
            memoProcessor = mock {
                everySuspend { processTemplates(any(), any()) } calls { (memo: String?, date: LocalDateTime) ->
                    memo?.replace("{day}", date.day.toString())
                }
            },
            overdueCalculator = mock { every { invoke(any(), any()) } returns ScheduleOverdue.Today },
            timeService = timeServiceMock,
            platform = mock {
                every { formatNumber(any<Double>(), any()) } calls { (value: Double, _: Int?) ->
                    value.toString().removeSuffix(".0")
                }
            }
        )
    }

    private fun done(day: Int, amount: Int, currency: Currency = main, change: TransactionDetails.() -> TransactionDetails = { this }) {
        transactions += TransactionDetails(
            transaction = Transaction(
                id = Uuid.random(),
                date = LocalDateTime(2026, 12, day, 9, 30),
                amount = BigDecimal.fromInt(amount)
            ),
            currencyId = currency.id,
            currency = currency
        ).change()
    }

    private fun weekly(day: Int, amount: Int, currency: Currency = main) {
        schedules += ScheduleDetails(
            transaction = ScheduledTransaction(
                id = Uuid.random(),
                type = ScheduleType.EveryWeek,
                date = LocalDateTime(2026, 12, day, 0, 0),
                nextPayDate = LocalDateTime(2026, 12, day, 0, 0),
                amount = BigDecimal.fromInt(amount),
                memo = "Day {day}"
            ),
            categoryName = "Food:Groceries",
            projectName = "Home",
            currencyID = currency.id,
            currency = currency
        )
    }

    private suspend fun CalendarViewModel.load(): CalendarUiState = source.first()

    @Test
    fun `today is selected first`() = runTest {
        val sut = createSut()

        assertEquals(today, sut.selectedDate.value)
        assertEquals(YearMonth(2026, 12), sut.load().month)
    }

    @Test
    fun `another month selects its first day and the current one selects today`() = runTest {
        val sut = createSut()

        sut.onEvent(CalendarEvent.SelectMonth(YearMonth(2027, 1)))
        assertEquals(LocalDate(2027, 1, 1), sut.selectedDate.value)
        assertEquals(YearMonth(2027, 1), sut.load().month)

        sut.onEvent(CalendarEvent.SelectMonth(YearMonth(2026, 12)))
        assertEquals(today, sut.selectedDate.value)
    }

    @Test
    fun `the shown month keeps the selected day`() = runTest {
        val sut = createSut()
        sut.onEvent(CalendarEvent.SelectDay(LocalDate(2026, 12, 24)))

        sut.onEvent(CalendarEvent.SelectMonth(YearMonth(2026, 12)))

        assertEquals(LocalDate(2026, 12, 24), sut.selectedDate.value)
    }

    @Test
    fun `today is selected from a distant month`() = runTest {
        val sut = createSut()
        sut.onEvent(CalendarEvent.SelectMonth(YearMonth(2020, 2)))

        sut.onEvent(CalendarEvent.SelectToday)

        assertEquals(today, sut.selectedDate.value)
    }

    @Test
    fun `a new day is today after the refresh`() = runTest {
        weekly(15, -100)
        val sut = createSut()
        today = LocalDate(2026, 12, 16)

        sut.onEvent(CalendarEvent.Refresh)

        val state = sut.load()
        assertEquals(today, state.today)
        assertTrue(state.days.getValue(LocalDate(2026, 12, 15)).hasOverdue)
    }

    @Test
    fun `totals are in the main currency`() = runTest {
        done(1, -60)
        done(11, 1600, foreign)
        weekly(25, -100, foreign)

        val state = createSut().load()

        assertEquals("3200", state.summary.income)
        assertNull(state.summary.plannedIncome)
        assertEquals("-360", state.summary.expenses)
        assertEquals("-300", state.summary.plannedExpenses)
        assertEquals("+2840", state.summary.net)
    }

    @Test
    fun `a day has its short and full amounts`() = runTest {
        done(1, -64)
        done(11, 3249)
        done(12, -1_250_000)

        val days = createSut().load().days

        assertEquals("-64", days.getValue(LocalDate(2026, 12, 1)).shortTotal)
        assertEquals("+3.2k", days.getValue(LocalDate(2026, 12, 11)).shortTotal)
        assertEquals("+3249", days.getValue(LocalDate(2026, 12, 11)).total)
        assertTrue(days.getValue(LocalDate(2026, 12, 12)).shortTotal!!.let { it.startsWith("-1.") && it.endsWith("M") })
    }

    @Test
    fun `a day with only transfers has no amount`() = runTest {
        done(6, -250) { copy(transaction = transaction.copy(otherTransactionId = Uuid.random())) }

        val day = createSut().load().days.getValue(LocalDate(2026, 12, 6))

        assertNull(day.shortTotal)
        assertNull(day.total)
        assertEquals(1, day.done.size)
    }

    @Test
    fun `a planned row has the date of its occurrence`() = runTest {
        weekly(17, -120)

        val days = createSut().load().days

        val later = days.getValue(LocalDate(2026, 12, 24)).planned.single()
        assertEquals("24.12", later.row.model.date.dateText)
        assertEquals("Day 24", later.row.model.memo)
        assertEquals(false, later.row.isNearest)
        assertEquals(true, days.getValue(LocalDate(2026, 12, 17)).planned.single().row.isNearest)
    }

    @Test
    fun `rows have only the fields of the display settings`() = runTest {
        fields = TransactionTemplateFields.all - TransactionTemplateFields.Project - TransactionTemplateFields.Memo
        weekly(17, -120)
        done(17, -5) { copy(projectName = "Home", receiverName = "Shop", transaction = transaction.copy(memo = "Note")) }

        val day = createSut().load().days.getValue(LocalDate(2026, 12, 17))

        assertNull(day.planned.single().row.model.projectName)
        assertNull(day.planned.single().row.model.memo)
        assertNull(day.done.single().row.model.projectName)
        assertNull(day.done.single().row.model.memo)
        assertEquals("Shop", day.done.single().row.model.receiverName)
    }

    @Test
    fun `the filter applies to the summary and days`() = runTest {
        done(1, -60)
        weekly(25, -100)
        val sut = createSut(CalendarFilter(isDoneShown = false))

        assertEquals(setOf(LocalDate(2026, 12, 25)), sut.load().days.keys)
        assertEquals("-100", sut.load().summary.expenses)

        sut.onEvent(CalendarEvent.ApplyFilter(CalendarFilter()))

        assertEquals("-160", sut.load().summary.expenses)
    }
}
