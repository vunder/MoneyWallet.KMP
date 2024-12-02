package ru.alexeystarchikov.moneywallet.reports.presentation.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.toDate
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import java.text.DateFormat

@Composable
fun getReportDatesSettingsValue(viewModel: ReportSettingsViewModel): String {
    val dateRange by viewModel.dateRange.collectAsState()
    return when (dateRange) {
        ReportDateRange.Months1 -> stringResource(R.string.report_settings_dates_month1)
        ReportDateRange.PrevMonth -> stringResource(R.string.report_settings_dates_prev_month)
        ReportDateRange.Months3 -> stringResource(R.string.report_settings_dates_months3)
        ReportDateRange.HalfYear -> stringResource(R.string.report_settings_dates_half_year)
        ReportDateRange.Year -> stringResource(R.string.report_settings_dates_year)
        ReportDateRange.AllTheTime -> stringResource(R.string.report_settings_dates_all_the_time)
        ReportDateRange.Custom -> {
            val dates by viewModel.dates.collectAsState()
            val dateFormat = DateFormat.getDateInstance(DateFormat.DEFAULT)
            String.format(
                "%s - %s",
                dateFormat.format(dates[0].toDate()),
                dateFormat.format(dates[1].toDate())
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatesSelectDialog(
    dateRange: ReportDateRange,
    startDate: LocalDate,
    endDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (Triple<ReportDateRange, LocalDate, LocalDate>) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var selectedIndex by remember(dateRange) { mutableIntStateOf(dateRange.ordinal) }
    val items = arrayOf(
        R.string.report_settings_dates_month1,
        R.string.report_settings_dates_prev_month,
        R.string.report_settings_dates_months3,
        R.string.report_settings_dates_half_year,
        R.string.report_settings_dates_year,
        R.string.report_settings_dates_custom,
        R.string.report_settings_dates_all_the_time
    )
    var requestStartDate by remember { mutableStateOf(false) }
    var requestEndDate by remember { mutableStateOf(false) }

    var startDateState by remember { mutableStateOf(startDate) }
    var endDateState by remember { mutableStateOf(endDate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(id = R.string.report_settings_dates)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = true }
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = stringResource(id = items[selectedIndex]),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Icon(
                            Icons.Default.ArrowDropDown, contentDescription = null,
                            modifier = Modifier
                        )
                    }
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        items.forEachIndexed { index, id ->
                            DropdownMenuItem(
                                text = { Text(stringResource(id = id)) },
                                onClick = {
                                    selectedIndex = index
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                // Custom
                if (selectedIndex == ReportDateRange.Custom.ordinal) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Row(
                            modifier = Modifier
                                .clickable { requestStartDate = true }
                                .align(Alignment.Bottom)
                        ) {
                            Text(
                                startDateState.toString(),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Icon(Icons.Default.DateRange, contentDescription = null)
                        }
                        Row(
                            modifier = Modifier
                                .clickable { requestEndDate = true }
                                .align(Alignment.Bottom)
                        ) {
                            Text(
                                endDateState.toString(),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Icon(Icons.Default.DateRange, contentDescription = null)
                        }
                    }

                    if (requestStartDate) {
                        val dateState =
                            rememberDatePickerState(
                                initialSelectedDateMillis = startDateState
                                    .atTime(0, 0)
                                    .toInstant(TimeZone.currentSystemDefault())
                                    .toEpochMilliseconds()
                            )
                        DatePickerDialog(
                            onDismissRequest = { requestStartDate = false },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        requestStartDate = false
                                        startDateState = Instant.fromEpochMilliseconds(
                                            dateState.selectedDateMillis ?: 0
                                        )
                                            .toLocalDateTime(TimeZone.currentSystemDefault())
                                            .date
                                    },
                                    enabled = dateState.selectedDateMillis != null
                                ) {
                                    Text(stringResource(id = R.string.dialog_ok))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { requestStartDate = false }) {
                                    Text(stringResource(id = R.string.dialog_cancel))
                                }
                            }
                        ) {
                            DatePicker(state = dateState)
                        }
                    }
                    if (requestEndDate) {
                        val dateState =
                            rememberDatePickerState(
                                initialSelectedDateMillis = endDateState
                                    .atTime(0, 0)
                                    .toInstant(TimeZone.currentSystemDefault())
                                    .toEpochMilliseconds()
                            )
                        DatePickerDialog(
                            onDismissRequest = { requestEndDate = false },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        requestEndDate = false
                                        endDateState = Instant.fromEpochMilliseconds(
                                            dateState.selectedDateMillis ?: 0
                                        )
                                            .toLocalDateTime(TimeZone.currentSystemDefault())
                                            .date
                                    },
                                    enabled = dateState.selectedDateMillis != null
                                ) {
                                    Text(stringResource(id = R.string.dialog_ok))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { requestEndDate = false }) {
                                    Text(stringResource(id = R.string.dialog_cancel))
                                }
                            }
                        ) {
                            DatePicker(state = dateState)
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onDismiss() },
                modifier = Modifier.padding(8.dp),
            ) {
                Text(stringResource(id = R.string.dialog_cancel))
            }

        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        Triple(
                            ReportDateRange.entries[selectedIndex],
                            startDateState,
                            endDateState
                        )
                    )
                },
                modifier = Modifier.padding(8.dp),
            ) {
                Text(stringResource(id = R.string.dialog_ok))
            }
        }
    )
}
