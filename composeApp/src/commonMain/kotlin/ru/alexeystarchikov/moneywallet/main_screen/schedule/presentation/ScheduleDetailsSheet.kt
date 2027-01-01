package ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import moneywallet.composeapp.generated.resources.AccountText
import moneywallet.composeapp.generated.resources.DateText
import moneywallet.composeapp.generated.resources.MemoText
import moneywallet.composeapp.generated.resources.ProjectText
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_content_copy_24
import moneywallet.composeapp.generated.resources.baseline_delete_24
import moneywallet.composeapp.generated.resources.baseline_edit_24
import moneywallet.composeapp.generated.resources.baseline_history_24
import moneywallet.composeapp.generated.resources.baseline_play_arrow_24
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.budget_edit
import moneywallet.composeapp.generated.resources.schedule_edit_and_execute
import moneywallet.composeapp.generated.resources.schedule_next
import moneywallet.composeapp.generated.resources.schedule_payments_left
import moneywallet.composeapp.generated.resources.schedule_repeats
import moneywallet.composeapp.generated.resources.schedule_show_history
import moneywallet.composeapp.generated.resources.transaction_duplicate
import moneywallet.composeapp.generated.resources.transaction_editor_field_tags
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextDaysRow
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetItem
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetSystemSpacer
import ru.alexeystarchikov.moneywallet.presentation.Tag
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

/** What can be done with a scheduled transaction */
internal class ScheduleActions(
    val onExecute: (ScheduleUiModel) -> Unit,
    val onPostpone: (ScheduleUiModel) -> Unit,
    val onSkip: (ScheduleUiModel) -> Unit,
    val onEditAndExecute: (ScheduleUiModel) -> Unit,
    val onEdit: (ScheduleUiModel) -> Unit,
    val onDuplicate: (ScheduleUiModel) -> Unit,
    val onHistory: (ScheduleUiModel) -> Unit,
    val onDelete: (ScheduleUiModel) -> Unit
)

/** Details and actions of a scheduled transaction; a later repeat can be only edited */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScheduleDetailsSheet(row: NextDaysRow, today: LocalDate, actions: ScheduleActions, onDismiss: () -> Unit) {
    val model = row.model
    fun run(action: (ScheduleUiModel) -> Unit): () -> Unit = {
        action(model)
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        ),
        dragHandle = {}
    ) {
        Column(Modifier.testTag("schedule-sheet").verticalScroll(rememberScrollState())) {
            Column(Modifier.padding(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 12.dp)) {
                SheetHeader(model)
                SheetDetails(row, today)
                if (row.isNearest)
                    ScheduleActionButtons(
                        modifier = Modifier.padding(top = 16.dp),
                        onExecute = run(actions.onExecute),
                        onPostpone = run(actions.onPostpone),
                        onSkip = run(actions.onSkip)
                    )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (row.isNearest)
                BottomSheetItem(
                    icon = Res.drawable.baseline_play_arrow_24,
                    text = stringResource(Res.string.schedule_edit_and_execute),
                    onClick = run(actions.onEditAndExecute)
                )
            BottomSheetItem(
                icon = Res.drawable.baseline_edit_24,
                text = stringResource(Res.string.budget_edit),
                onClick = run(actions.onEdit)
            )
            if (row.isNearest) {
                BottomSheetItem(
                    icon = Res.drawable.baseline_content_copy_24,
                    text = stringResource(Res.string.transaction_duplicate),
                    onClick = run(actions.onDuplicate)
                )
                BottomSheetItem(
                    icon = Res.drawable.baseline_history_24,
                    text = stringResource(Res.string.schedule_show_history),
                    onClick = run(actions.onHistory)
                )
                BottomSheetItem(
                    icon = Res.drawable.baseline_delete_24,
                    text = stringResource(Res.string.budget_delete),
                    color = customColors.dashboardAmountNegativeColor,
                    onClick = run(actions.onDelete)
                )
            }
            BottomSheetSystemSpacer()
        }
    }
}

@Composable
private fun SheetHeader(model: ScheduleUiModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            modifier = Modifier.weight(1f).semantics { heading() },
            text = model.title(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = model.amount.text,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = model.amount.color,
            maxLines = 1
        )
    }
    model.receiverText()?.let {
        Text(
            text = it,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SheetDetails(row: NextDaysRow, today: LocalDate) {
    val model = row.model
    val date = model.date.value.date
    Column(Modifier.padding(top = 12.dp)) {
        val dateText = listOfNotNull(model.date.dateText, model.date.year?.toString()).joinToString(" ")
        DetailRow(
            stringResource(if (row.isNearest) Res.string.schedule_next else Res.string.DateText),
            "${currentPlatform.getShortWeekNames()[date.dayOfWeek.ordinal]}, $dateText · ${relativeDateText(date, today)}"
        )
        val rule = model.repeatRule()
        if (rule.isNotEmpty()) {
            // Payments are counted from the next one, not from a later repeat
            val left = model.remainingOccurrences?.takeIf { row.isNearest }
                ?.let { pluralStringResource(Res.plurals.schedule_payments_left, it, it) }
            DetailRow(stringResource(Res.string.schedule_repeats), listOfNotNull(rule, left).joinToString())
        }
        model.accountName?.let { DetailRow(stringResource(Res.string.AccountText), it) }
        model.projectText()?.let { DetailRow(stringResource(Res.string.ProjectText), it) }
        model.memo?.ifBlank { null }?.let { DetailRow(stringResource(Res.string.MemoText), it) }
        if (model.tags.isNotEmpty())
            DetailRow(stringResource(Res.string.transaction_editor_field_tags)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
                    model.tags.forEach { Tag(it) }
                }
            }
    }
}

@Composable
private fun DetailRow(label: String, value: String) = DetailRow(label) {
    Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.End
    )
}

@Composable
private fun DetailRow(label: String, value: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { value() }
    }
}
