package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_repeat_24
import moneywallet.composeapp.generated.resources.baseline_today_24
import moneywallet.composeapp.generated.resources.schedule_history_next
import moneywallet.composeapp.generated.resources.schedule_history_next_last
import moneywallet.composeapp.generated.resources.schedule_history_progress
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.cardPart
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.accountText
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.color
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.receiverText
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.repeatRule
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.title
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistorySummary
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.SeriesProgress

/** Longer series have one bar, as the parts would be too small */
private const val MAX_PARTS = 12
private val BarHeight = 6.dp

/** What is paid, how often and when the next time is */
@Composable
internal fun HistorySummaryCard(summary: HistorySummary, modifier: Modifier = Modifier) {
    val schedule = summary.schedule
    Column(
        modifier
            .fillMaxWidth()
            .cardPart(isFirst = true, isLast = true)
            .padding(16.dp)
            .testTag("history-summary")
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                modifier = Modifier.weight(1f).alignByBaseline().semantics { heading() },
                text = schedule.title(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                modifier = Modifier.alignByBaseline(),
                text = schedule.amount.text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = schedule.amount.color,
                maxLines = 1
            )
        }
        val receiver = schedule.receiverText()
        val account = schedule.accountText()
        if (receiver != null || account != null)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryText(receiver.orEmpty(), Modifier.weight(1f))
                if (account != null) SecondaryText(account, Modifier.weight(1f), TextAlign.End)
            }
        Spacer(Modifier.height(12.dp))
        summary.progress?.let { ProgressBar(it, Modifier.padding(bottom = 6.dp)) }
        RepeatRow(schedule, summary.progress)
        NextDate(schedule, Modifier.padding(top = 12.dp))
    }
}

@Composable
private fun SecondaryText(text: String, modifier: Modifier = Modifier, textAlign: TextAlign = TextAlign.Start) = Text(
    modifier = modifier,
    text = text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = textAlign
)

@Composable
private fun ProgressBar(progress: SeriesProgress, modifier: Modifier = Modifier) {
    val passedColor = MaterialTheme.colorScheme.primary
    val leftColor = MaterialTheme.colorScheme.outlineVariant
    val shape = RoundedCornerShape(BarHeight / 2)
    if (progress.total in 1..MAX_PARTS)
        Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(progress.total) {
                val color = if (it < progress.passed) passedColor else leftColor
                Box(Modifier.weight(1f).height(BarHeight).background(color, shape))
            }
        }
    else if (progress.total > 0)
        Box(modifier.fillMaxWidth().height(BarHeight).clip(shape).background(leftColor)) {
            Box(Modifier.fillMaxWidth(progress.passed.toFloat() / progress.total).fillMaxHeight().background(passedColor))
        }
}

@Composable
private fun RepeatRow(schedule: ScheduleUiModel, progress: SeriesProgress?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            modifier = Modifier.size(16.dp),
            painter = painterResource(
                if (schedule.type == ScheduleType.Once) Res.drawable.baseline_today_24 else Res.drawable.baseline_repeat_24
            ),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SecondaryText(schedule.repeatRule(), Modifier.weight(1f))
        if (progress != null)
            SecondaryText(stringResource(Res.string.schedule_history_progress, progress.passed, progress.total))
    }
}

@Composable
private fun NextDate(schedule: ScheduleUiModel, modifier: Modifier = Modifier) {
    val next = stringResource(Res.string.schedule_history_next, schedule.date.dateText)
    if (!schedule.isLastOccurrence) {
        Text(
            modifier = modifier,
            text = next,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        return
    }
    val text = stringResource(Res.string.schedule_history_next_last, next)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(customColors.budgetWarningTrackColor, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        WarningIcon(Modifier.size(20.dp))
        Text(
            text = buildAnnotatedString {
                append(text)
                val start = text.indexOf(next)
                if (start >= 0) addStyle(SpanStyle(fontWeight = FontWeight.SemiBold), start, start + next.length)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = customColors.budgetWarningTextColor
        )
    }
}
