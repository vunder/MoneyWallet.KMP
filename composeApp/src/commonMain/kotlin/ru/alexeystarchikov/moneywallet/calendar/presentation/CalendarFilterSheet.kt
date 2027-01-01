package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_check_24
import moneywallet.composeapp.generated.resources.calendar_done
import moneywallet.composeapp.generated.resources.calendar_filter
import moneywallet.composeapp.generated.resources.calendar_filter_apply
import moneywallet.composeapp.generated.resources.calendar_filter_reset
import moneywallet.composeapp.generated.resources.calendar_filter_show
import moneywallet.composeapp.generated.resources.calendar_filter_transfers
import moneywallet.composeapp.generated.resources.calendar_filter_type
import moneywallet.composeapp.generated.resources.calendar_planned
import moneywallet.composeapp.generated.resources.dashboard_all
import moneywallet.composeapp.generated.resources.dashboard_expense
import moneywallet.composeapp.generated.resources.dashboard_income
import moneywallet.composeapp.generated.resources.title_accounts
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarAccount
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarFilter
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarPaymentType
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetSystemSpacer

/** Changes are applied together by the button; Reset shows everything at once */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarFilterSheet(
    filter: CalendarFilter,
    accounts: List<CalendarAccount>,
    onApply: (CalendarFilter) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf(filter) }
    fun apply(value: CalendarFilter) {
        onApply(value)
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
        Column(Modifier.testTag("calendar-filter").padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    modifier = Modifier.weight(1f).semantics { heading() },
                    text = stringResource(Res.string.calendar_filter),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = { apply(CalendarFilter()) }) {
                    Text(stringResource(Res.string.calendar_filter_reset))
                }
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Chips(stringResource(Res.string.calendar_filter_show)) {
                    Chip(stringResource(Res.string.calendar_done), draft.isDoneShown) {
                        draft = draft.copy(isDoneShown = !draft.isDoneShown)
                    }
                    Chip(stringResource(Res.string.calendar_planned), draft.isPlannedShown) {
                        draft = draft.copy(isPlannedShown = !draft.isPlannedShown)
                    }
                }
                Chips(stringResource(Res.string.calendar_filter_type)) {
                    CalendarPaymentType.entries.forEach { type ->
                        val name = when (type) {
                            CalendarPaymentType.Income -> Res.string.dashboard_income
                            CalendarPaymentType.Expense -> Res.string.dashboard_expense
                            CalendarPaymentType.Transfer -> Res.string.calendar_filter_transfers
                        }
                        Chip(stringResource(name), type in draft.types) {
                            draft = draft.copy(types = draft.types.toggle(type))
                        }
                    }
                }
                Chips(stringResource(Res.string.title_accounts)) {
                    Chip(stringResource(Res.string.dashboard_all), draft.accounts.isEmpty()) {
                        draft = draft.copy(accounts = emptySet())
                    }
                    accounts.forEach { account ->
                        Chip(account.name, account.id in draft.accounts) {
                            draft = draft.copy(accounts = draft.accounts.toggle(account.id))
                        }
                    }
                }
            }
            Button(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                // Nothing would be shown without them
                enabled = (draft.isDoneShown || draft.isPlannedShown) && draft.types.isNotEmpty(),
                onClick = { apply(draft) }
            ) {
                Text(stringResource(Res.string.calendar_filter_apply))
            }
            BottomSheetSystemSpacer()
        }
    }
}

private fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item

@Composable
private fun Chips(title: String, chips: @Composable () -> Unit) {
    Text(
        modifier = Modifier.padding(top = 12.dp).semantics { heading() },
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { chips() }
}

@Composable
private fun Chip(text: String, isSelected: Boolean, onClick: () -> Unit) = FilterChip(
    selected = isSelected,
    onClick = onClick,
    label = { Text(text) },
    leadingIcon = if (isSelected) {
        {
            Icon(
                modifier = Modifier.size(FilterChipDefaults.IconSize),
                painter = painterResource(Res.drawable.baseline_check_24),
                contentDescription = null
            )
        }
    } else null
)
