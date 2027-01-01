package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_access_time_24
import moneywallet.composeapp.generated.resources.baseline_add_24
import moneywallet.composeapp.generated.resources.baseline_bolt_24
import moneywallet.composeapp.generated.resources.baseline_check_24
import moneywallet.composeapp.generated.resources.baseline_chevron_right_24
import moneywallet.composeapp.generated.resources.baseline_delete_24
import moneywallet.composeapp.generated.resources.baseline_edit_24
import moneywallet.composeapp.generated.resources.baseline_remove_24
import moneywallet.composeapp.generated.resources.baseline_skip_next_24
import moneywallet.composeapp.generated.resources.baseline_warning_24
import moneywallet.composeapp.generated.resources.schedule_history_last
import moneywallet.composeapp.generated.resources.schedule_history_open_transaction
import moneywallet.composeapp.generated.resources.schedule_history_removed
import moneywallet.composeapp.generated.resources.schedule_history_was_now
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.color
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryRowModel
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.ScheduleChange

private val CircleSize = 28.dp
private val LineWidth = 2.dp
private val ArrowSize = 20.dp
private val ChangeLabelWidth = 104.dp

/**
 * An entry of the timeline. The line goes down to the next entry when [isConnected].
 * [onOpenTransaction] is used only when the entry has an existing transaction.
 */
@Composable
internal fun HistoryEntryRow(
    row: HistoryRowModel,
    isConnected: Boolean,
    onOpenTransaction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val item = row.current
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (item.hasTransaction)
                    Modifier.clickable(
                        onClickLabel = stringResource(Res.string.schedule_history_open_transaction),
                        onClick = onOpenTransaction
                    )
                else Modifier.semantics(mergeDescendants = true) {}
            )
            .drawBehind {
                if (isConnected) {
                    val x = CircleSize.toPx() / 2
                    drawLine(lineColor, Offset(x, CircleSize.toPx()), Offset(x, size.height), LineWidth.toPx())
                }
            }
            .padding(bottom = 16.dp)
    ) {
        EntryIcon(item.editMode)
        Column(Modifier.weight(1f).padding(start = 12.dp, top = 2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    modifier = Modifier.weight(1f).alignByBaseline(),
                    text = stringResource(item.editMode.label),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    modifier = Modifier.alignByBaseline(),
                    text = item.processingDateText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            EntryDetails(item)
            row.changes.forEach { ChangeRow(it) }
        }
        // The place of the arrow is kept, so that dates are on one line
        Box(Modifier.padding(start = 4.dp, top = 4.dp).size(ArrowSize)) {
            if (item.hasTransaction)
                Icon(
                    painterResource(Res.drawable.baseline_chevron_right_24),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
        }
    }
}

@Composable
private fun EntryIcon(mode: ScheduleEditHistory) {
    val icon = when (mode) {
        ScheduleEditHistory.Create -> Res.drawable.baseline_add_24
        ScheduleEditHistory.Edit -> Res.drawable.baseline_edit_24
        ScheduleEditHistory.Delete -> Res.drawable.baseline_delete_24
        ScheduleEditHistory.Skip -> Res.drawable.baseline_skip_next_24
        ScheduleEditHistory.Postpone -> Res.drawable.baseline_access_time_24
        ScheduleEditHistory.Execute, ScheduleEditHistory.EditAndExecute -> Res.drawable.baseline_check_24
        ScheduleEditHistory.ExecuteAutomatically -> Res.drawable.baseline_bolt_24
        ScheduleEditHistory.NothingToExecute, ScheduleEditHistory.NothingToExecuteAutomatically ->
            Res.drawable.baseline_remove_24
    }
    val colors = MaterialTheme.colorScheme
    // Without a background there is an outline
    val (background, tint) = when {
        mode.isExecution -> colors.primary to colors.onPrimary
        mode == ScheduleEditHistory.Create || mode == ScheduleEditHistory.Edit ->
            colors.primaryContainer to colors.onPrimaryContainer
        mode == ScheduleEditHistory.Delete -> colors.errorContainer to colors.onErrorContainer
        else -> null to colors.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .size(CircleSize)
            .then(
                if (background != null) Modifier.background(background, CircleShape)
                else Modifier.border(LineWidth, colors.outlineVariant, CircleShape)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(16.dp), tint = tint)
    }
}

@Composable
private fun EntryDetails(item: HistoryItemModel) {
    val details = item.details()
    val isPostponed = item.editMode == ScheduleEditHistory.Postpone
    val isAmountShown = item.editMode.isExecution
    if (details != null || isPostponed || isAmountShown)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val modifier = Modifier.weight(1f).alignByBaseline()
            if (isPostponed) PostponeDates(item, modifier)
            else Text(
                modifier = modifier,
                text = details.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isAmountShown)
                Text(
                    modifier = Modifier.alignByBaseline(),
                    text = item.amount.text,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = item.amount.color,
                    maxLines = 1
                )
        }
    if (item.editMode == ScheduleEditHistory.Skip && item.isLastOccurrence)
        Row(
            modifier = Modifier.padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WarningIcon(Modifier.size(16.dp))
            Text(
                text = stringResource(Res.string.schedule_history_last),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = customColors.budgetWarningTextColor
            )
        }
}

@Composable
private fun PostponeDates(item: HistoryItemModel, modifier: Modifier) {
    val from = item.postponedFromText
    val to = item.postponedToText
    val spoken = if (from == null) to else stringResource(Res.string.schedule_history_was_now, from, to)
    Text(
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
        text = listOfNotNull(from, to).joinToString(" → "),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** The old value is struck through, which screen readers do not announce, so they get both values in words */
@Composable
private fun ChangeRow(change: ScheduleChange) {
    val label = change.field.label()
    val old = change.oldValue?.text()
    val new = change.newValue?.text() ?: stringResource(Res.string.schedule_history_removed)
    val spoken = if (old == null) new else stringResource(Res.string.schedule_history_was_now, old, new)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .clearAndSetSemantics { contentDescription = "$label: $spoken" },
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            modifier = Modifier.width(ChangeLabelWidth),
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val oldColor = MaterialTheme.colorScheme.onSurfaceVariant
        Text(
            modifier = Modifier.weight(1f),
            text = buildAnnotatedString {
                if (old != null) {
                    withStyle(SpanStyle(color = oldColor, textDecoration = TextDecoration.LineThrough)) { append(old) }
                    append(" → ")
                }
                append(new)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
internal fun WarningIcon(modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(Res.drawable.baseline_warning_24),
        contentDescription = null,
        modifier = modifier,
        tint = customColors.budgetWarningTextColor
    )
}
