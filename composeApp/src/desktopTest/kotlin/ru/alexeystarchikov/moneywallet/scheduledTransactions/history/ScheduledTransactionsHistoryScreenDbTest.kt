package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.SavedStateHandle
import androidx.room3.Room
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application.ScheduledTransactionHistoryViewModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation.ScheduledTransactionsHistoryScreen
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

/** The history page refreshes with a real database and pager. */
@OptIn(ExperimentalTestApi::class)
class ScheduledTransactionsHistoryScreenDbTest {
    private val database = MoneyWalletDatabase(
        MoneyWalletDatabaseInternal.createInstance(Room.inMemoryDatabaseBuilder<MoneyWalletDatabaseInternal>())
    )
    private val scheduleId = Uuid.random()
    private val preserveDecimals = MutableSharedFlow<Boolean>(replay = 1)
    private val start = LocalDate(2026, 1, 1)

    @AfterTest
    fun close() = database.close()

    /** Entry [number] is skipped on that day of the year */
    private suspend fun add(number: Int) = database.historyScheduledTransactionDao.add(
        HistoryScheduledTransaction(
            id = Uuid.random(),
            editMode = ScheduleEditHistory.Skip,
            processingDate = start.plus(DatePeriod(days = number)).atTime(8, 0),
            parentId = scheduleId,
            accountId = database.accountDao.all().first().id,
            type = ScheduleType.EveryDay,
            nextPayDate = start.plus(DatePeriod(days = number + 1)).atTime(0, 0)
        )
    )

    private fun time(number: Int) = start.plus(DatePeriod(days = number)).let {
        "${it.day.toString().padStart(2, '0')} ${currentPlatform.getShortMonthNames()[it.month.ordinal]}, 08:00"
    }

    private fun ComposeUiTest.open(entries: Int) {
        runBlocking {
            (0 until entries).forEach { add(it) }
            preserveDecimals.emit(true)
        }
        val viewModel = ScheduledTransactionHistoryViewModel(
            SavedStateHandle(),
            database,
            mock(MockMode.autofill),
            currentPlatform,
            mock<TransactionPreferenceAccessor> { every { preserveDecimalsFlow } returns preserveDecimals }
        )
        viewModel.setId(scheduleId)
        setContent { AppTheme { ScheduledTransactionsHistoryScreen(viewModel, onEditTransaction = {}, onBack = {}) } }
        waitFor(time(entries - 1))
    }

    private fun ComposeUiTest.waitFor(text: String) =
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun savingSettingsKeepsTheHistory() = runComposeUiTest {
        open(entries = 3)

        runBlocking {
            preserveDecimals.emit(true)
            preserveDecimals.emit(false)
            add(3)
        }

        waitFor(time(3))
        waitFor(time(0))
    }

    @Test
    fun newEntryDoesNotMoveTheVisibleOnes() = runComposeUiTest {
        open(entries = 40)
        onNodeWithTag("history-timeline").performScrollToNode(hasText(time(15)))
        val top = onNodeWithText(time(15)).getBoundsInRoot().top

        runBlocking { add(40) }
        // Entries and the header of their year
        waitUntil(timeoutMillis = 10_000) {
            onNodeWithTag("history-timeline").fetchSemanticsNode().config[SemanticsProperties.CollectionInfo].rowCount == 42
        }
        waitForIdle()

        assertEquals(top, onNodeWithText(time(15)).getBoundsInRoot().top)
        onNodeWithTag("history-timeline").performScrollToNode(hasText(time(40)))
    }
}
