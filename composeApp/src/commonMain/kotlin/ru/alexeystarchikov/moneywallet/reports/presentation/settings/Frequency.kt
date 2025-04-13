package ru.alexeystarchikov.moneywallet.reports.presentation.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.format.MonthNames
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.report_settings_dates_custom_year_month_name
import moneywallet.composeapp.generated.resources.report_settings_report_frequency
import moneywallet.composeapp.generated.resources.report_settings_report_frequency_custom_year
import moneywallet.composeapp.generated.resources.report_settings_report_frequency_day
import moneywallet.composeapp.generated.resources.report_settings_report_frequency_month
import moneywallet.composeapp.generated.resources.report_settings_report_frequency_week
import moneywallet.composeapp.generated.resources.report_settings_report_frequency_year
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency

@Composable
fun getReportFrequencySettingsValue(viewModel: ReportSettingsViewModel): String {
    val frequency by viewModel.frequency.collectAsState(initial = ReportFrequency.Month)
    return stringResource(
        when (frequency) {
            ReportFrequency.Day -> Res.string.report_settings_report_frequency_day
            ReportFrequency.Week -> Res.string.report_settings_report_frequency_week
            ReportFrequency.Month -> Res.string.report_settings_report_frequency_month
            ReportFrequency.Year -> Res.string.report_settings_report_frequency_year
            ReportFrequency.CustomYear -> Res.string.report_settings_report_frequency_custom_year
        }
    )
}

@Composable
fun ReportFrequencySelectDialog(
    selectedItem: ReportFrequency,
    date: LocalDate,
    onConfirm: (ReportFrequency, LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedItemState by remember { mutableStateOf(selectedItem) }
    var dateState by remember { mutableStateOf(date) }

    val items = remember {
        mapOf(
            ReportFrequency.Day to Res.string.report_settings_report_frequency_day,
            ReportFrequency.Week to Res.string.report_settings_report_frequency_week,
            ReportFrequency.Month to Res.string.report_settings_report_frequency_month,
            ReportFrequency.Year to Res.string.report_settings_report_frequency_year,
            ReportFrequency.CustomYear to Res.string.report_settings_report_frequency_custom_year
        )
    }
    AlertDialog(
        onDismissRequest = { onDismiss() },
        title = { Text(text = stringResource(Res.string.report_settings_report_frequency)) },
        text = {
            Column {
                items.forEach { (value, stringId) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = value == selectedItemState,
                                enabled = value != selectedItemState,
                                onClick = { selectedItemState = value },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = value == selectedItemState,
                            onClick = null
                        )
                        Text(
                            modifier = Modifier.padding(start = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            text = stringResource(stringId)
                        )
                    }
                }

                // Custom Year
                if (selectedItemState == ReportFrequency.CustomYear) {
                    MonthSelector(
                        date = dateState,
                        onDateChange = { dateState = it }
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onDismiss() }
            ) {
                Text(stringResource(Res.string.dialog_cancel))
            }

        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(selectedItemState, dateState)
                }
            ) {
                Text(stringResource(Res.string.dialog_ok))
            }
        }
    )
}

@Composable
private fun MonthSelector(
    date: LocalDate,
    onDateChange: (LocalDate) -> Unit
) {
    var yearMonthSelectorExpanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier
        .fillMaxWidth()
        .padding(top = 8.dp)
        .clickable { yearMonthSelectorExpanded = true }
    ) {
        val formatter = remember {
            LocalDate.Format {
                monthName(MonthNames(currentPlatform.getMonthNames()))
            }
        }
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(Res.string.report_settings_dates_custom_year_month_name),
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = formatter.format(date),
                style = MaterialTheme.typography.bodyLarge
            )
        }

        if (yearMonthSelectorExpanded) {
            val currentYear = remember { currentLocalDateTime().date.year }
            DropdownMenu(
                expanded = yearMonthSelectorExpanded,
                onDismissRequest = { yearMonthSelectorExpanded = false }
            ) {
                currentPlatform.getMonthNames().forEachIndexed { index, name ->
                    DropdownMenuItem(
                        text = { Text(name) },
                        onClick = {
                            onDateChange(
                                LocalDate(currentYear, index + 1, 1)
                            )
                            yearMonthSelectorExpanded = false
                        }
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun PreviewReportFrequencySelectDialog() {
    AppTheme {
        ReportFrequencySelectDialog(
            selectedItem = ReportFrequency.CustomYear,
            currentLocalDateTime().date,
            onConfirm = { _, _ -> },
            onDismiss = {}
        )
    }
}
