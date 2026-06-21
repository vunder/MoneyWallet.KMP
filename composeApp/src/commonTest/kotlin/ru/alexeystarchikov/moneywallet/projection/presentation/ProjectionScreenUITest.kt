package ru.alexeystarchikov.moneywallet.projection.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.MutableSharedFlow
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.projection.application.ProjectionViewModel
import ru.alexeystarchikov.moneywallet.services.TimeService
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
}
