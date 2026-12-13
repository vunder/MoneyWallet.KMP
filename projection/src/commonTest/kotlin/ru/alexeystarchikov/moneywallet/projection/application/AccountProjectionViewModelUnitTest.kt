package ru.alexeystarchikov.moneywallet.projection.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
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
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountTransactionUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid
import kotlin.test.assertIs
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.models.AccountType

class AccountProjectionViewModelUnitTest {
    private val accountId = Uuid.random()
    private val currency = Currency(
        id = Uuid.random(),
        name = "Dollar",
        isoCode = "USD",
        suffix = "$",
        isPrefix = true,
        digits = 2,
        isMain = true
    )

    private fun schedule(nextPayDate: LocalDateTime) = ScheduleDetails(
        transaction = ScheduledTransaction(
            id = Uuid.random(),
            accountId = accountId,
            amount = BigDecimal.fromInt(100),
            type = ScheduleType.Once,
            date = nextPayDate,
            nextPayDate = nextPayDate
        ),
        accountName = "Cash",
        currencyID = currency.id,
        currency = currency,
        tags = emptyList()
    )

    private fun createViewModel(
        schedules: List<ScheduleDetails>,
        budgets: List<Budget>
    ): AccountProjectionViewModel {
        val scheduleDaoMock = mock<ScheduledTransactionDao>(MockMode.autofill) {
            every { getProjectionFlow(accountId) } returns flowOf(schedules)
        }
        val budgetDaoMock = mock<BudgetDao>(MockMode.autofill) {
            every { getProjectionBudgetsForAccount(accountId) } returns flowOf(budgets)
        }
        val currencyDaoMock = mock<CurrencyDao>(MockMode.autofill) {
            everySuspend { getForAccount(accountId) } returns currency
        }
        val accountDaoMock = mock<AccountDao>(MockMode.autofill) {
            everySuspend { getBalanceBeforeDate(any(), any()) } returns BigDecimal.fromInt(1000)
            everySuspend { getBalanceBetweenDates(any(), any(), any()) } returns BigDecimal.ZERO
        }
        val database = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { scheduledTransactionDao } returns scheduleDaoMock
            every { budgetDao } returns budgetDaoMock
            every { currencyDao } returns currencyDaoMock
            every { accountDao } returns accountDaoMock
        }
        val preferences = mock<TransactionPreferenceAccessor>(MockMode.autofill) {
            every { dateFormatFlow } returns flowOf("dd.MM.yyyy")
            every { timeFormat } returns "HH:mm"
            every { showTimeFlow } returns flowOf(false)
            every { preserveDecimalsFlow } returns flowOf(false)
            every { transactionTemplateFieldsFlow } returns flowOf(TransactionTemplateFields.all)
        }
        val memoProcessor = mock<MemoProcessor>(MockMode.autofill) {
            everySuspend { processTemplates(any(), any()) } returns null
        }
        val platform = mock<Platform> {
            every { getMonthNames() } returns listOf(
                "January", "February", "March", "April", "May", "June", "July",
                "August", "September", "October", "November", "December"
            )
            every { formatNumber(any<Double>(), any()) } calls { it.arg<Double>(0).toInt().toString() }
        }
        val timeService = mock<TimeService>(MockMode.autofill) {
            every { getLocalDate() } returns LocalDate(2026, 4, 1)
        }

        return AccountProjectionViewModel(
            database = database,
            transactionPreferenceAccessor = preferences,
            memoProcessor = memoProcessor,
            platform = platform,
            timeService = timeService
        ).apply { setAccountId(accountId) }
    }

    @Test
    fun `projection should include budget-only groups for months without scheduled transactions`() =
        runTest {
            val budgets = listOf(
                Budget(name = "Food", type = BudgetType.Monthly, limit = BigDecimal.fromInt(50))
            )

            val result = createViewModel(emptyList(), budgets).projection.first()

            assertEquals(listOf("April 2026", "May 2026"), result.map { it.first.date })
            result.forEach { (header, items) ->
                assertEquals("$50", header.budgetAmount)
                assertEquals("$1000", header.balance)
                assertEquals(0, items.size)
            }
        }

    @Test
    fun `projection should merge scheduled months with budget-only months in date order`() =
        runTest {
            val budgets = listOf(
                Budget(name = "Food", type = BudgetType.Monthly, limit = BigDecimal.fromInt(50))
            )

            val result = createViewModel(
                listOf(schedule(LocalDateTime(2026, 5, 10, 0, 0))),
                budgets
            ).projection.first()

            assertEquals(listOf("April 2026", "May 2026"), result.map { it.first.date })
            assertEquals(listOf(0, 1), result.map { it.second.size })
            assertEquals("$150", result[1].first.amount)
        }

    @Test
    fun `projected items should use shared account transaction model with balance after`() = runTest {
        val result = createViewModel(
            listOf(schedule(LocalDateTime(2026, 5, 10, 0, 0))),
            emptyList()
        ).projection.first()

        val item: AccountTransactionUiModel.DataUiModel = result.single().second.single()
        assertEquals(AccountBalance(BigDecimal.fromInt(1100), "$1100"), item.balance)
    }

    @Test
    fun `projected transfer should be transfer amount with other account`() = runTest {
        val transfer = schedule(LocalDateTime(2026, 5, 10, 0, 0)).let {
            it.copy(
                transaction = it.transaction.copy(
                    amount = BigDecimal.fromInt(-100),
                    otherTransactionId = Uuid.random()
                ),
                otherAccountName = "Bank",
                otherAccountType = AccountType.BankAccount
            )
        }

        val item = createViewModel(listOf(transfer), emptyList())
            .projection.first().single().second.single()

        val amount = assertIs<Amount.TransferAmount>(item.amount)
        assertEquals(false, amount.isIncome)
        assertEquals("Bank", item.otherAccountName)
        assertEquals(AccountType.BankAccount, item.otherAccountType)
    }

    @Test
    fun `projection should be empty without budgets and scheduled transactions`() = runTest {
        val result = createViewModel(emptyList(), emptyList()).projection.first()

        assertEquals(0, result.size)
    }
}
