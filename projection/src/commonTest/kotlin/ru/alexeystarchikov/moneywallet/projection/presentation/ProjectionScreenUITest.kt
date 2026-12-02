package ru.alexeystarchikov.moneywallet.projection.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.MutableSharedFlow
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.projection.application.ProjectionViewModel
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.answering.calls
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepository
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.uuid.Uuid
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ProjectionScreenUITest {

    @Test
    fun rendersWithoutCrashWhenNoScheduledTransactionsExist() = runComposeUiTest {
        // getProjectionFlow + allObservable use non-emitting flows so combine never fires,
        // which means getSummary/getProjectedTransactions (both make suspend DB calls) are
        // never invoked — avoids everySuspend stubs for sumTransactions etc.
        val scheduledTxDaoMock = mock<ScheduledTransactionDao>(MockMode.autofill) {
            every { getProjectionFlow() } returns MutableSharedFlow()
        }
        val budgetDaoMock = mock<BudgetDao> {
            every { allObservable } returns MutableSharedFlow()
        }
        val dbMock = mock<IMoneyWalletDatabase> {
            every { scheduledTransactionDao } returns scheduledTxDaoMock
            every { budgetDao } returns budgetDaoMock
        }

        val vm = ProjectionViewModel(
            database = dbMock,
            transactionPreferenceAccessor = mock(MockMode.autofill),
            memoProcessor = mock(MockMode.autofill),
            platform = mock(MockMode.autofill),
            timeService = mock(MockMode.autofill)
        )

        setContent {
            ProjectionScreen(
                viewModel = vm,
                onGoBack = {}
            )
        }
    }

    @Test
    fun rendersProjectedTransactionWithBalance() = runComposeUiTest {
        val accountId = Uuid.random()
        val currency = Currency(
            id = Uuid.random(), name = "Dollar", isoCode = "USD", suffix = "$",
            isPrefix = true, digits = 2, isMain = true
        )
        val date = LocalDateTime(2026, 4, 15, 0, 0)
        val schedule = ScheduleDetails(
            transaction = ScheduledTransaction(
                id = Uuid.random(), accountId = accountId, amount = BigDecimal.fromInt(-40),
                type = ScheduleType.Once, date = date, nextPayDate = date
            ),
            accountName = "Wallet",
            currencyID = currency.id,
            currency = currency,
            tags = emptyList()
        )
        val dbMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { scheduledTransactionDao } returns mock<ScheduledTransactionDao>(MockMode.autofill) {
                every { getProjectionFlow() } returns flowOf(listOf(schedule))
            }
            every { budgetDao } returns mock<BudgetDao>(MockMode.autofill) {
                every { allObservable } returns flowOf(emptyList())
            }
            every { currencyDao } returns mock<CurrencyDao>(MockMode.autofill) {
                everySuspend { getForAccount(accountId) } returns currency
            }
            every { currencyRateDao } returns mock<CurrencyRateDao>(MockMode.autofill) {
                everySuspend { getRateForCurrency(any()) } returns 1.0
            }
            every { transactionDao } returns mock<TransactionDao>(MockMode.autofill) {
                everySuspend { sumTransactions(any()) } returns BigDecimal.ZERO
            }
            every { currencyRepo } returns mock<CurrencyRepository>(MockMode.autofill) {
                every { mainCurrency } returns MutableSharedFlow<Currency>(replay = 1).apply { tryEmit(currency) }
            }
        }
        val vm = ProjectionViewModel(
            database = dbMock,
            transactionPreferenceAccessor = mock<TransactionPreferenceAccessor>(MockMode.autofill) {
                every { dateFormatFlow } returns flowOf("dd.MM.yyyy")
                every { preserveDecimalsFlow } returns flowOf(false)
            },
            memoProcessor = mock(MockMode.autofill),
            platform = mock<Platform>(MockMode.autofill) {
                every { getMonthNames() } returns List(12) { "M$it" }
                every { formatNumber(any<Double>(), any()) } calls { it.arg<Double>(0).toInt().toString() }
            },
            timeService = mock<TimeService>(MockMode.autofill) {
                every { getLocalDate() } returns LocalDate(2026, 4, 1)
            }
        )

        setContent { ProjectionScreen(viewModel = vm, onGoBack = {}) }

        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Wallet").fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Wallet").assertIsDisplayed()
        onNodeWithText("15.04.2026").assertIsDisplayed()
    }
}
