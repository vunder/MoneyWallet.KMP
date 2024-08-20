package ru.alexeystarchikov.moneywallet.Reports.presentation.settings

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kizitonwose.calendar.core.atStartOfMonth
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.application.ReportSettingsViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.Reports.useCases.toDateWithoutTime
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

@Composable
fun getReportFrequencySettingsValue(viewModel: ReportSettingsViewModel): String {
    val frequency by viewModel.frequency.collectAsState(initial = ReportFrequency.Month)
    return stringResource(
        when (frequency) {
            ReportFrequency.Day -> R.string.report_settings_report_frequency_day
            ReportFrequency.Week -> R.string.report_settings_report_frequency_week
            ReportFrequency.Month -> R.string.report_settings_report_frequency_month
            ReportFrequency.Year -> R.string.report_settings_report_frequency_year
            ReportFrequency.CustomYear -> R.string.report_settings_report_frequency_custom_year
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
            ReportFrequency.Day to R.string.report_settings_report_frequency_day,
            ReportFrequency.Week to R.string.report_settings_report_frequency_week,
            ReportFrequency.Month to R.string.report_settings_report_frequency_month,
            ReportFrequency.Year to R.string.report_settings_report_frequency_year,
            ReportFrequency.CustomYear to R.string.report_settings_report_frequency_custom_year
        )
    }
    AlertDialog(
        onDismissRequest = { onDismiss() },
        title = { Text(text = stringResource(id = R.string.report_settings_report_frequency)) },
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
                            text = stringResource(id = stringId)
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
                Text(stringResource(id = R.string.dialog_cancel))
            }

        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(selectedItemState, dateState)
                }
            ) {
                Text(stringResource(id = R.string.dialog_ok))
            }
        }
    )
}

@OptIn(ExperimentalStdlibApi::class)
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
        val formatter = SimpleDateFormat("LLLL", Locale.getDefault())
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(id = R.string.report_settings_dates_custom_year_month_name),
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = formatter.format(date.toDateWithoutTime()),
                style = MaterialTheme.typography.bodyLarge
            )
        }

        if (yearMonthSelectorExpanded) {
            DropdownMenu(
                expanded = yearMonthSelectorExpanded,
                onDismissRequest = { yearMonthSelectorExpanded = false }
            ) {
                java.time.Month.entries.forEach {
                    DropdownMenuItem(
                        text = {
                            Text(
                                formatter.format(
                                    date
                                        .withMonth(it.value)
                                        .toDateWithoutTime()
                                )
                            )
                        },
                        onClick = {
                            onDateChange(
                                YearMonth.now()
                                    .withMonth(it.value)
                                    .atStartOfMonth()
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
            LocalDate.now(),
            onConfirm = { _, _ -> },
            onDismiss = {}
        )
    }
}
