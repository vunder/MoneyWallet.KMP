package ru.alexeystarchikov.moneywallet.accounts.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.resetAnswers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.MonthNames
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.HistoryScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.projection.application.AccountProjectionViewModel
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class AccountProjectionViewModelUnitTest {
    private lateinit var scheduleDaoMock: ScheduledTransactionDao
    private lateinit var accountDaoMock: AccountDao
    private lateinit var budgetDaoMock: BudgetDao
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var historyDaoMock: HistoryScheduledTransactionDao
    private lateinit var transactionPreferenceAccessor: TransactionPreferenceAccessor
    private lateinit var memoProcessorMock: MemoProcessor
    private lateinit var timeServiceMock: TimeService

    private lateinit var sut: AccountProjectionViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        transactionPreferenceAccessor = mock {
            every { preserveDecimalsFlow } returns flowOf(false)
            every { dateFormatFlow } returns flowOf("")
            every { timeFormat } returns ""
            every { showTimeFlow } returns flowOf(false)
            every { transactionTemplateFieldsFlow } returns flowOf(TransactionTemplateFields(0))
        }
        memoProcessorMock = mock {
            everySuspend {
                processTemplates(any<String>(), any())
            } calls { (text: String, _: LocalDateTime) -> text }
        }

        scheduleDaoMock = mock {
            every { getProjectionFlow(any()) } returns flowOf(emptyList())
        }
        accountDaoMock = mock {
            everySuspend {
                getBalanceBeforeDate(any(), any())
            } returns BigDecimal.ONE
        }
        budgetDaoMock = mock {
            every { getProjectionBudgetsForAccount(any()) } returns flowOf(emptyList())
        }
        currencyDaoMock = mock {
            everySuspend { getForAccount(any()) } returns Currency.UNKNOWN
        }
        historyDaoMock = mock {
            every { getLastHistory(any()) } returns flowOf(null)
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { scheduledTransactionDao } returns scheduleDaoMock
            every { accountDao } returns accountDaoMock
            every { budgetDao } returns budgetDaoMock
            every { currencyDao } returns currencyDaoMock
            every { historyScheduledTransactionDao } returns historyDaoMock
        }

        val platformMock = mock<Platform> {
            every { getMonthNames() } returns MonthNames.ENGLISH_ABBREVIATED.names
            every { formatNumber(any(), any()) } returns ""
        }
        timeServiceMock = mock {
            every { getLocalDate() } returns LocalDate(2026, 6, 26)
        }

        sut = AccountProjectionViewModel(
            databaseMock,
            transactionPreferenceAccessor,
            memoProcessorMock,
            platformMock,
            timeServiceMock
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `projection should have projection count`() = runTest {
        everySuspend {
            accountDaoMock.getBalanceBetweenDates(any(), any(), any())
        } returns BigDecimal.zero()
        listOf(
            Pair(1f, 2),
            Pair(2f, 3),
            Pair(11f, 12),
            Pair(12f, 24),
            Pair(13f, 36),
            Pair(16f, 72),
            Pair(20f, 120)
        ).forEach { (factor, count) ->
            resetAnswers(scheduleDaoMock)
            every { scheduleDaoMock.getProjectionFlow(any()) } returns flowOf(
                listOf(
                    ScheduleDetails(
                        transaction = ScheduledTransaction(
                            type = ScheduleType.EveryDay,
                            nextPayDate = currentLocalDateTime()
                        ),
                        currencyID = Uuid.new(),
                        currency = Currency.UNKNOWN,
                        tags = emptyList()
                    )
                )
            )
            sut.setAccountId(Uuid.new())
            sut.setFactor(factor)

            val result = sut.projection.first()

            assertEquals(count, result.size)
        }
    }

    @Test
    fun `projection should include budgets in headers`() = runTest {
        everySuspend {
            accountDaoMock.getBalanceBetweenDates(any(), any(), any())
        } returns BigDecimal.zero()

        val accountId = Uuid.new()
        every { scheduleDaoMock.getProjectionFlow(accountId) } returns flowOf(
            listOf(
                ScheduleDetails(
                    transaction = ScheduledTransaction(
                        accountId = accountId,
                        type = ScheduleType.Once,
                        nextPayDate = currentLocalDateTime(),
                        date = currentLocalDateTime()
                    ),
                    currencyID = Uuid.new(),
                    currency = Currency.UNKNOWN,
                    tags = emptyList()
                )
            )
        )
        every { budgetDaoMock.getProjectionBudgetsForAccount(accountId) } returns flowOf(
            listOf(
                Budget(name = "No account budget", type = BudgetType.Monthly),
                Budget(name = "Assigned account budget", type = BudgetType.Yearly)
            )
        )

        sut.setAccountId(accountId)

        val result = sut.projection.first()
        val firstHeader = result.first().first

        assertEquals(2, firstHeader.budgetContributions.size)
        assertEquals(
            setOf("No account budget", "Assigned account budget"),
            firstHeader.budgetContributions.map { it.name }.toSet()
        )
    }

    @Test
    fun `projection should exclude budgets assigned to other account`() = runTest {
        everySuspend {
            accountDaoMock.getBalanceBetweenDates(any(), any(), any())
        } returns BigDecimal.zero()

        val accountA = Uuid.new()
        val accountB = Uuid.new()

        every { scheduleDaoMock.getProjectionFlow(accountA) } returns flowOf(
            listOf(
                ScheduleDetails(
                    transaction = ScheduledTransaction(
                        accountId = accountA,
                        type = ScheduleType.Once,
                        nextPayDate = currentLocalDateTime(),
                        date = currentLocalDateTime()
                    ),
                    currencyID = Uuid.new(),
                    currency = Currency.UNKNOWN,
                    tags = emptyList()
                )
            )
        )
        every { scheduleDaoMock.getProjectionFlow(accountB) } returns flowOf(
            listOf(
                ScheduleDetails(
                    transaction = ScheduledTransaction(
                        accountId = accountB,
                        type = ScheduleType.Once,
                        nextPayDate = currentLocalDateTime(),
                        date = currentLocalDateTime()
                    ),
                    currencyID = Uuid.new(),
                    currency = Currency.UNKNOWN,
                    tags = emptyList()
                )
            )
        )

        every { budgetDaoMock.getProjectionBudgetsForAccount(accountA) } returns flowOf(
            listOf(
                Budget(name = "Common", type = BudgetType.Monthly),
                Budget(name = "Only A", type = BudgetType.Monthly)
            )
        )
        every { budgetDaoMock.getProjectionBudgetsForAccount(accountB) } returns flowOf(
            listOf(
                Budget(name = "Common", type = BudgetType.Monthly),
                Budget(name = "Only B", type = BudgetType.Monthly)
            )
        )

        sut.setAccountId(accountA)
        val accountABudgets = sut.projection.first().first().first.budgetContributions.map { it.name }
        assertEquals(setOf("Common", "Only A"), accountABudgets.toSet())

        sut.setAccountId(accountB)
        val accountBBudgets = sut.projection.first().first().first.budgetContributions.map { it.name }
        assertEquals(setOf("Common", "Only B"), accountBBudgets.toSet())
    }
}
