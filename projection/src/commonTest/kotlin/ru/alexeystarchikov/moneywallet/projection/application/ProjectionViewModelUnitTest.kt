package ru.alexeystarchikov.moneywallet.projection.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.NumberFormatter
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepository
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.projection.domain.Period
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.uuid.Uuid

class ProjectionViewModelUnitTest {
    private lateinit var preferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var memoProcessorMock: MemoProcessor
    private lateinit var platformMock: Platform
    private lateinit var timeServiceMock: TimeService
    private lateinit var scheduleDaoMock: ScheduledTransactionDao

    private lateinit var sut: ProjectionViewModel

    @BeforeTest
    fun setup() {
        scheduleDaoMock = mock {
            every { getProjectionFlow() } returns flowOf(emptyList())
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { scheduledTransactionDao } returns scheduleDaoMock
        }
        preferenceAccessorMock = mock()
        memoProcessorMock = mock()
        platformMock = mock()
        timeServiceMock = mock()

        sut = ProjectionViewModel(
            databaseMock,
            preferenceAccessorMock,
            memoProcessorMock,
            platformMock,
            timeServiceMock
        )
    }

    @Test
    fun `period should be Months when setting factor more than 11`() = runTest {
        for (i in 0..11) {
            sut.setFactor(i.toFloat())
            val result = sut.period.first()
            assertIs<Period.Months>(result, "should be months for $i")
            assertEquals(i + 1, result.count)
        }
    }

    @Test
    fun `period should be Years when setting factor is more than 11`() = runTest {
        for (i in 12..20) {
            sut.setFactor(i.toFloat())
            val result = sut.period.first()
            assertIs<Period.Years>(result, "should be years for $i")
            assertEquals(i - 10, result.count)
        }
    }

    @Test
    fun `uiState should include per-budget contributions and add budgets to group amount`() =
        runTest {
            val accountId = Uuid.random()
            val currency = Currency(
                id = Uuid.random(),
                name = "Dollar",
                isoCode = "USD",
                suffix = "$",
                isPrefix = true,
                digits = 2,
                isMain = true
            )

            val projectionSchedule = ScheduleDetails(
                transaction = ScheduledTransaction(
                    id = Uuid.random(),
                    accountId = accountId,
                    amount = BigDecimal.fromInt(100),
                    type = ScheduleType.Once,
                    date = LocalDateTime(2026, 4, 15, 0, 0),
                    nextPayDate = LocalDateTime(2026, 4, 15, 0, 0)
                ),
                accountName = "Cash",
                currencyID = currency.id,
                currency = currency,
                tags = emptyList()
            )
            val budgets = listOf(
                Budget(name = "Food", type = BudgetType.Monthly, limit = BigDecimal.fromInt(50)),
                Budget(name = "Travel", type = BudgetType.Yearly, limit = BigDecimal.fromInt(120)),
                Budget(name = "Snacks", type = BudgetType.Weekly, limit = BigDecimal.fromInt(10))
            )

            val projectionDao = mock<ScheduledTransactionDao>(MockMode.autofill) {
                every { getProjectionFlow() } returns flowOf(listOf(projectionSchedule))
            }
            val budgetDaoMock = mock<BudgetDao>(MockMode.autofill) {
                every { allObservable } returns flowOf(budgets)
            }
            val currencyDaoMock = mock<CurrencyDao>(MockMode.autofill) {
                everySuspend { getForAccount(accountId) } returns currency
            }
            val currencyRateDaoMock = mock<CurrencyRateDao>(MockMode.autofill) {
                everySuspend { getRateForCurrency(any()) } returns 1.0
            }
            val transactionDaoMock = mock<TransactionDao>(MockMode.autofill) {
                everySuspend { sumTransactions(any()) } returns BigDecimal.ZERO
            }
            val currencyRepoMock = mock<CurrencyRepository>(MockMode.autofill) {
                every { mainCurrency } returns MutableSharedFlow<Currency>(replay = 1).apply {
                    tryEmit(currency)
                }
            }
            val database = mock<IMoneyWalletDatabase>(MockMode.autofill) {
                every { scheduledTransactionDao } returns projectionDao
                every { budgetDao } returns budgetDaoMock
                every { currencyDao } returns currencyDaoMock
                every { currencyRateDao } returns currencyRateDaoMock
                every { transactionDao } returns transactionDaoMock
                every { currencyRepo } returns currencyRepoMock
            }

            val preferences = mock<TransactionPreferenceAccessor>(MockMode.autofill) {
                every { dateFormatFlow } returns flowOf("dd.MM.yyyy")
                every { preserveDecimalsFlow } returns flowOf(false)
            }
            val memoProcessor = mock<MemoProcessor>(MockMode.autofill) {
                everySuspend { processTemplates(any(), any()) } returns null
            }
            val platform = object : Platform {
                override val name = "test"
                override val deviceName = "test"
                override val platform = "test"
                override val language = "en"
                override val country = "US"
                override fun getShortWeekNames(): List<String> = emptyList()
                override fun getWeekNames(): List<String> = emptyList()
                override fun getShortMonthNames(): List<String> = emptyList()
                override fun getMonthNames(): List<String> = listOf(
                    "January",
                    "February",
                    "March",
                    "April",
                    "May",
                    "June",
                    "July",
                    "August",
                    "September",
                    "October",
                    "November",
                    "December"
                )

                override val decimalSeparator = "."
                override val groupingSeparator = " "
                override val shortDateFormat = "dd.MM.yyyy"
                override val shortTimeFormat = "HH:mm"
                override val firstDayOfWeek = 1
                override fun getFirstDayOfWeek(locale: String): Int = 1
                override val timeZoneSeconds = 0

                override fun formatNumber(value: Float, digits: Int?): String =
                    value.toInt().toString()

                override fun formatNumber(value: Double, digits: Int?): String =
                    value.toInt().toString()

                override fun formatNumber(
                    value: Double,
                    decimalSeparator: Char,
                    groupingSeparator: Char
                ): String =
                    value.toInt().toString()

                override fun getNumberFormatter(
                    decimalSeparator: Char,
                    groupingSeparator: Char
                ): NumberFormatter =
                    object : NumberFormatter {
                        override fun format(value: Double): String = value.toInt().toString()
                    }
            }
            val timeService = mock<TimeService>(MockMode.autofill) {
                every { getLocalDate() } returns LocalDate(2026, 4, 1)
            }

            val projectionViewModel = ProjectionViewModel(
                database = database,
                transactionPreferenceAccessor = preferences,
                memoProcessor = memoProcessor,
                platform = platform,
                timeService = timeService
            )

            val result = projectionViewModel.uiState.first()
            val projectionGroup = result.second.first().first

            assertEquals("$210", projectionGroup.amount)
            assertEquals("$110", projectionGroup.budgetAmount)
            assertEquals(3, projectionGroup.budgetContributions.size)

            val monthly = projectionGroup.budgetContributions.first { it.name == "Food" }
            assertEquals(BudgetType.Monthly, monthly.type)
            assertEquals("$50", monthly.amount)
            assertEquals(null, monthly.limitAmount)

            val yearly = projectionGroup.budgetContributions.first { it.name == "Travel" }
            assertEquals(BudgetType.Yearly, yearly.type)
            assertEquals("$10", yearly.amount)
            assertEquals("$120", yearly.limitAmount)

            val weekly = projectionGroup.budgetContributions.first { it.name == "Snacks" }
            assertEquals(BudgetType.Weekly, weekly.type)
            assertEquals("$50", weekly.amount)
            assertEquals("$10", weekly.limitAmount)
        }
}
