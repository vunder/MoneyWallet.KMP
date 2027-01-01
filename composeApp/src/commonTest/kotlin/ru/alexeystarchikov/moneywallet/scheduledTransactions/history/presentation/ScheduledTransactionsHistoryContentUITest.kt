package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.AccountText
import moneywallet.composeapp.generated.resources.MemoText
import moneywallet.composeapp.generated.resources.ReceiverText
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.recurring_template_once
import moneywallet.composeapp.generated.resources.schedule_history_due
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_create
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_delete
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_edit
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_edit_and_execute
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_execute
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_execute_automatically
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_nothing_to_execute
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_nothing_to_execute_automatically
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_postpone
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_skip
import moneywallet.composeapp.generated.resources.schedule_history_first_payment
import moneywallet.composeapp.generated.resources.schedule_history_last
import moneywallet.composeapp.generated.resources.schedule_history_next
import moneywallet.composeapp.generated.resources.schedule_history_next_last
import moneywallet.composeapp.generated.resources.schedule_history_no_dates
import moneywallet.composeapp.generated.resources.schedule_history_progress
import moneywallet.composeapp.generated.resources.schedule_history_removed
import moneywallet.composeapp.generated.resources.schedule_history_transaction_deleted
import moneywallet.composeapp.generated.resources.schedule_history_was_now
import moneywallet.composeapp.generated.resources.schedule_transfer
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryListItem
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryRowModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistorySummary
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.ScheduleHistoryUiState
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.SeriesProgress
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.withYears
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ScheduledTransactionsHistoryContentUITest {
    private val data = MutableStateFlow(PagingData.empty<HistoryListItem>())
    private val opened = mutableListOf<String>()
    private var texts = emptyMap<String, String>()

    private val schedule = ScheduleUiModel(
        date = TransactionDate(null, "06 Dec 2026", "", LocalDateTime(2026, 12, 6, 0, 0)),
        amount = Amount.ExpenseAmount("$-65", BigDecimal.ZERO),
        categoryName = "Phone & internet",
        receiverName = "Verizon",
        accountName = "Credit card",
        type = ScheduleType.EveryMonth
    )
    private val endless = HistorySummary(schedule, progress = null)

    private fun item(
        mode: ScheduleEditHistory,
        id: String = mode.name,
        year: Int = 2026,
        change: HistoryItemModel.() -> HistoryItemModel = { this }
    ) = HistoryItemModel(
        id = id,
        editMode = mode,
        processingDateText = "07 Oct, 10:00",
        year = year,
        receiverName = "Verizon",
        accountName = "Credit card",
        amount = Amount.ExpenseAmount("$-72", BigDecimal.ZERO),
        categoryName = "Phone",
        projectName = null,
        memo = null,
        hasSplits = false,
        otherAccountName = null,
        type = ScheduleType.EveryMonth,
        repeatPeriod = null,
        repeatCount = null,
        nextPayDateText = "05 Nov 2026",
        plannedDateText = "05 Oct 2026",
        dueText = "05 Oct",
        postponedFromText = "05 Oct",
        postponedToText = "07 Oct",
        payedCount = 0
    ).change()

    private fun show(vararg items: HistoryItemModel, previous: HistoryItemModel? = null) {
        data.value = PagingData.from(items.map { HistoryRowModel(it, previous) }).withYears()
    }

    private fun ComposeUiTest.setHistory(summary: HistorySummary? = endless, width: Dp = 400.dp) {
        setContent {
            val due = stringResource(Res.string.schedule_history_due, "05 Oct")
            texts = mapOf(
                "due" to due,
                "due, deleted" to "$due. " + stringResource(Res.string.schedule_history_transaction_deleted),
                "next" to stringResource(Res.string.schedule_history_next, "05 Nov 2026"),
                "first" to stringResource(Res.string.schedule_history_first_payment, "05 Nov 2026"),
                "postponed" to stringResource(Res.string.schedule_history_was_now, "05 Oct", "07 Oct"),
                "account change" to stringResource(Res.string.AccountText) + ": " +
                    stringResource(Res.string.schedule_history_was_now, "Cash", "Credit card"),
                "memo added" to stringResource(Res.string.MemoText) + ": Family plan",
                "receiver removed" to stringResource(Res.string.ReceiverText) + ": " +
                    stringResource(Res.string.schedule_history_was_now, "Verizon", stringResource(Res.string.schedule_history_removed)),
                "progress" to stringResource(Res.string.schedule_history_progress, 3, 4),
                "summary next" to stringResource(Res.string.schedule_history_next, "06 Dec 2026"),
                "summary last" to stringResource(
                    Res.string.schedule_history_next_last,
                    stringResource(Res.string.schedule_history_next, "06 Dec 2026")
                )
            )
            resources = listOf(
                Res.string.schedule_history_edit_type_create, Res.string.schedule_history_edit_type_edit,
                Res.string.schedule_history_edit_type_delete, Res.string.schedule_history_edit_type_skip,
                Res.string.schedule_history_edit_type_postpone, Res.string.schedule_history_edit_type_execute,
                Res.string.schedule_history_edit_type_edit_and_execute,
                Res.string.schedule_history_edit_type_execute_automatically,
                Res.string.schedule_history_edit_type_nothing_to_execute,
                Res.string.schedule_history_edit_type_nothing_to_execute_automatically,
                Res.string.schedule_history_last, Res.string.schedule_history_no_dates, Res.string.schedule_transfer,
                Res.string.recurring_template_once
            ).associateWith { stringResource(it) }
            AppTheme {
                Box(Modifier.requiredSize(width, 700.dp)) {
                    ScheduledTransactionsHistoryContent(
                        state = ScheduleHistoryUiState(summary),
                        data = data.collectAsLazyPagingItems(),
                        onOpenTransaction = { opened += it }
                    )
                }
            }
        }
        waitForIdle()
    }

    private var resources = emptyMap<StringResource, String>()
    private fun text(name: String) = texts.getValue(name)
    private fun text(resource: StringResource) = resources.getValue(resource)

    @Test
    fun summaryOfASeriesShowsProgressAndTheLastPaymentInWords() = runComposeUiTest {
        setHistory(HistorySummary(schedule.copy(isLastOccurrence = true), SeriesProgress(3, 4)))

        listOf("Phone & internet", "Verizon", "Credit card", "$-65", text("progress"), text("summary last"))
            .forEach { onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun summaryOfAnEndlessScheduleHasNoProgress() = runComposeUiTest {
        setHistory()

        onNodeWithText(text("summary next")).assertIsDisplayed()
        onNodeWithText(text("progress")).assertDoesNotExist()
        onNodeWithText(text("summary last")).assertDoesNotExist()
    }

    @Test
    fun summaryOfAOneTimeScheduleShowsItsOnlyDate() = runComposeUiTest {
        setHistory(HistorySummary(schedule.copy(type = ScheduleType.Once), progress = null))

        onNodeWithText(text(Res.string.recurring_template_once)).assertIsDisplayed()
        onNodeWithText(text("summary next")).assertIsDisplayed()
        onNodeWithText(text("summary last")).assertDoesNotExist()
    }

    @Test
    fun summaryOfATransferShowsItsAccounts() = runComposeUiTest {
        setHistory(
            HistorySummary(
                schedule.copy(amount = Amount.TransferAmount("$65", BigDecimal.ZERO, false), otherAccountName = "Savings"),
                progress = null
            )
        )

        onNodeWithText("Credit card → Savings").assertIsDisplayed()
        onNodeWithText(text(Res.string.schedule_transfer)).assertIsDisplayed()
    }

    @Test
    fun deletedScheduleHasOnlyTheTimeline() = runComposeUiTest {
        show(item(ScheduleEditHistory.Delete))
        setHistory(summary = null)

        onNodeWithTag("history-summary").assertDoesNotExist()
        onNodeWithText(text(Res.string.schedule_history_edit_type_delete)).assertIsDisplayed()
    }

    @Test
    fun everyTypeHasItsLabelAndDetails() = runComposeUiTest {
        show(*ScheduleEditHistory.entries.map { item(it) }.toTypedArray())
        setHistory(summary = null)

        mapOf(
            Res.string.schedule_history_edit_type_create to hasText(text("first")),
            Res.string.schedule_history_edit_type_skip to hasText(text("next")),
            Res.string.schedule_history_edit_type_postpone to hasContentDescription(text("postponed")),
            Res.string.schedule_history_edit_type_execute to hasText(text("due")),
            Res.string.schedule_history_edit_type_execute_automatically to hasText(text("due")),
            Res.string.schedule_history_edit_type_edit_and_execute to hasText(text("due")),
            Res.string.schedule_history_edit_type_nothing_to_execute to hasText(text(Res.string.schedule_history_no_dates)),
            Res.string.schedule_history_edit_type_nothing_to_execute_automatically to
                hasText(text(Res.string.schedule_history_no_dates)),
            Res.string.schedule_history_edit_type_edit to hasText("07 Oct, 10:00"),
            Res.string.schedule_history_edit_type_delete to hasText("07 Oct, 10:00")
        ).forEach { (label, details) ->
            val entry = hasText(text(label)) and details
            onNodeWithTag("history-timeline").performScrollToNode(entry)
            onNode(entry).assertIsDisplayed()
        }
    }

    @Test
    fun onlyExecutionsShowTheAmount() = runComposeUiTest {
        show(item(ScheduleEditHistory.Execute), item(ScheduleEditHistory.Skip))
        setHistory(summary = null)

        onNodeWithText("$-72").assertIsDisplayed()
        onNode(hasText(text(Res.string.schedule_history_edit_type_execute)) and hasText("$-72")).assertIsDisplayed()
    }

    @Test
    fun skipBeforeTheLastPaymentSaysSoAndTheLastSkipHasNoNextDate() = runComposeUiTest {
        show(
            item(ScheduleEditHistory.Skip, id = "last") { copy(repeatCount = 4, payedCount = 4, processingDateText = "last") },
            item(ScheduleEditHistory.Skip, id = "previous") { copy(repeatCount = 4, payedCount = 3) }
        )
        setHistory(summary = null)

        onNode(hasText(text("next")) and hasText(text(Res.string.schedule_history_last)) and hasText("07 Oct, 10:00"))
            .assertIsDisplayed()
        onNode(hasText(text("next")) and hasText("last")).assertDoesNotExist()
    }

    @Test
    fun changesAreAnnouncedWithOldAndNewValues() = runComposeUiTest {
        val previous = item(ScheduleEditHistory.Create) { copy(accountName = "Cash") }
        show(
            item(ScheduleEditHistory.Edit) {
                copy(memo = "Family plan", receiverName = null, nextPayDateText = plannedDateText.orEmpty())
            },
            previous = previous
        )
        setHistory(summary = null)

        listOf("account change", "memo added", "receiver removed").forEach {
            onNode(hasContentDescription(text(it))).assertIsDisplayed()
        }
    }

    @Test
    fun onlyAnEntryWithATransactionOpensIt() = runComposeUiTest {
        show(
            item(ScheduleEditHistory.Execute, id = "1") { copy(hasTransaction = true) },
            item(ScheduleEditHistory.ExecuteAutomatically, id = "2") { copy(isTransactionDeleted = true) }
        )
        setHistory(summary = null)

        onNodeWithText(text(Res.string.schedule_history_edit_type_execute)).assertHasClickAction().performClick()
        onNodeWithText(text("due, deleted")).assertHasNoClickAction()
        assertEquals(listOf("1"), opened)
    }

    @Test
    fun entriesAreGroupedByYear() = runComposeUiTest {
        show(
            item(ScheduleEditHistory.Skip, year = 2026),
            item(ScheduleEditHistory.Execute, year = 2025),
            item(ScheduleEditHistory.Create, year = 2025)
        )
        setHistory(summary = null)

        val tops = listOf(
            "2026", text(Res.string.schedule_history_edit_type_skip),
            "2025", text(Res.string.schedule_history_edit_type_execute), text(Res.string.schedule_history_edit_type_create)
        ).map { onNodeWithText(it).getBoundsInRoot().top }
        assertEquals(tops.sorted(), tops)
    }

    @Test
    fun summaryIsAboveTheTimelineOnAPhone() = runComposeUiTest {
        show(item(ScheduleEditHistory.Create))
        setHistory()

        assertTrue(
            onNodeWithTag("history-summary").getBoundsInRoot().bottom <= onNodeWithText("2026").getBoundsInRoot().top
        )
    }

    @Test
    fun summaryIsNextToTheTimelineOnAWideScreen() = runComposeUiTest {
        show(item(ScheduleEditHistory.Create))
        setHistory(width = 1000.dp)

        assertTrue(
            onNodeWithTag("history-summary").getBoundsInRoot().right <= onNodeWithText("2026").getBoundsInRoot().left
        )
    }

    @Test
    fun scrollPositionIsKeptWhenAnEntryIsAdded() = runComposeUiTest {
        fun entry(number: Int) = item(ScheduleEditHistory.Skip, id = "$number") { copy(processingDateText = "entry $number") }
        val entries = (1..40).map(::entry)
        show(*entries.toTypedArray())
        setHistory()
        onNodeWithTag("history-timeline").performScrollToNode(hasText("entry 30"))
        val top = onNodeWithText("entry 30").getBoundsInRoot().top

        show(entry(0), *entries.toTypedArray())
        waitForIdle()

        assertEquals(top, onNodeWithText("entry 30").getBoundsInRoot().top)
    }
}
