package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDateTime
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
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryYear
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.ScheduleHistoryUiState
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.SeriesProgress
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.withYears

/** The summary is next to the timeline when the page is at least this wide */
private val MinTwoPanesWidth = 720.dp
private val SummaryWidth = 360.dp
private val MaxTimelineWidth = 680.dp
private val ScreenPadding = 16.dp
private val PanesGap = 32.dp

/** History of a schedule; [state] is null until it is loaded */
@Composable
internal fun ScheduledTransactionsHistoryContent(
    state: ScheduleHistoryUiState?,
    data: LazyPagingItems<HistoryListItem>,
    onOpenTransaction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLow)) {
        val listState = rememberLazyListState()
        // The summary is the first row on a phone: added later, it would be above the visible rows
        if (state == null) return@BoxWithConstraints
        val isTwoPanes = maxWidth >= MinTwoPanesWidth
        val timeline = @Composable { timelineModifier: Modifier, summary: HistorySummary? ->
            LazyColumn(
                modifier = timelineModifier.testTag("history-timeline"),
                state = listState,
                contentPadding = PaddingValues(ScreenPadding)
            ) {
                if (summary != null)
                    item(key = "summary", contentType = "summary") {
                        HistorySummaryCard(summary, Modifier.padding(bottom = 8.dp))
                    }
                items(
                    count = data.itemCount,
                    key = {
                        when (val item = data.peek(it)) {
                            is HistoryYear -> "year ${item.year}"
                            is HistoryRowModel -> item.current.id
                            null -> "row $it"
                        }
                    },
                    contentType = { if (data.peek(it) is HistoryYear) "year" else "entry" }
                ) { index ->
                    when (val item = data[index]) {
                        is HistoryYear -> YearHeader(item.year)
                        is HistoryRowModel -> HistoryEntryRow(
                            row = item,
                            isConnected = index + 1 < data.itemCount && data.peek(index + 1) is HistoryRowModel,
                            onOpenTransaction = { onOpenTransaction(item.current.id) }
                        )
                        null -> Unit
                    }
                }
            }
        }
        if (isTwoPanes)
            Row(horizontalArrangement = Arrangement.spacedBy(PanesGap - ScreenPadding)) {
                state.summary?.let {
                    Column(
                        Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(start = ScreenPadding, top = ScreenPadding, bottom = ScreenPadding)
                            .width(minOf(SummaryWidth, this@BoxWithConstraints.maxWidth * 0.4f))
                    ) { HistorySummaryCard(it) }
                }
                timeline(Modifier.weight(1f, fill = false).widthIn(max = MaxTimelineWidth).fillMaxHeight(), null)
            }
        else timeline(Modifier.fillMaxSize(), state.summary)
    }
}

@Composable
private fun YearHeader(year: Int) {
    Text(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).semantics { heading() },
        text = year.toString(),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
}

@Preview
@Composable
private fun ScheduledTransactionsHistoryContentPreview() {
    fun amount(text: String) = Amount.ExpenseAmount(text, BigDecimal.ZERO)
    fun item(mode: ScheduleEditHistory, date: String, year: Int = 2026) = HistoryItemModel(
        id = "$mode $date",
        editMode = mode,
        processingDateText = date,
        year = year,
        receiverName = "Verizon",
        accountName = "Credit card",
        amount = amount("$-65"),
        categoryName = "Phone & internet",
        projectName = null,
        memo = null,
        hasSplits = false,
        otherAccountName = null,
        type = ScheduleType.EveryMonth,
        repeatPeriod = null,
        repeatCount = 4,
        nextPayDateText = "06 Dec 2026",
        dueText = "05 Oct",
        postponedFromText = "05 Oct",
        postponedToText = "07 Oct",
        payedCount = 3
    )
    val created = item(ScheduleEditHistory.Create, "20 Aug, 10:00", 2025)
    val rows = listOf(
        item(ScheduleEditHistory.Delete, "20 Nov, 10:00"),
        item(ScheduleEditHistory.Skip, "06 Nov, 10:00"),
        item(ScheduleEditHistory.Execute, "07 Oct, 10:00").copy(hasTransaction = true),
        item(ScheduleEditHistory.Postpone, "05 Oct, 10:00"),
        item(ScheduleEditHistory.EditAndExecute, "07 Sep, 10:00").copy(
            amount = amount("$-72"),
            accountName = "Checking",
            isTransactionDeleted = true
        ),
        item(ScheduleEditHistory.ExecuteAutomatically, "07 Aug, 10:00").copy(hasTransaction = true),
        item(ScheduleEditHistory.Edit, "22 Jul, 10:00").copy(memo = "Family plan, 2 lines", receiverName = null),
        item(ScheduleEditHistory.NothingToExecuteAutomatically, "07 Jul, 10:00", 2025),
        created
    ).map { HistoryRowModel(it, created) }
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ScheduledTransactionsHistoryContent(
            state = ScheduleHistoryUiState(
                HistorySummary(
                    schedule = ScheduleUiModel(
                        date = TransactionDate(null, "06 Dec 2026", "", LocalDateTime(2026, 12, 6, 0, 0)),
                        amount = amount("$-65"),
                        categoryName = "Phone & internet",
                        receiverName = "Verizon",
                        accountName = "Credit card",
                        type = ScheduleType.EveryMonth,
                        isLastOccurrence = true
                    ),
                    progress = SeriesProgress(3, 4)
                )
            ),
            data = remember { flowOf(PagingData.from(rows).withYears()) }.collectAsLazyPagingItems(),
            onOpenTransaction = {}
        )
    }
}
