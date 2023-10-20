package ru.alexeystarchikov.moneywallet.Reports.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.maxkeppeker.sheets.core.models.base.rememberUseCaseState
import com.maxkeppeler.sheets.calendar.CalendarDialog
import com.maxkeppeler.sheets.calendar.models.CalendarConfig
import com.maxkeppeler.sheets.calendar.models.CalendarSelection
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.Reports.useCases.toDateAtEndOfDay
import ru.alexeystarchikov.moneywallet.Reports.useCases.toDateWithoutTime
import java.text.DateFormat
import java.time.ZoneId
import java.util.Date

@Composable
fun getReportDatesSettingsValue(dateRange: ReportDateRange, configuration: ReportConfiguration) =
    when (dateRange) {
        ReportDateRange.Months1 -> stringResource(R.string.report_settings_dates_month1)
        ReportDateRange.PrevMonth -> stringResource(R.string.report_settings_dates_prev_month)
        ReportDateRange.Months3 -> stringResource(R.string.report_settings_dates_months3)
        ReportDateRange.HalfYear -> stringResource(R.string.report_settings_dates_half_year)
        ReportDateRange.Year -> stringResource(R.string.report_settings_dates_year)
        ReportDateRange.FiscalYear -> stringResource(R.string.report_settings_dates_fiscal_year)
        ReportDateRange.AllTheTime -> stringResource(R.string.report_settings_dates_all_the_time)
        ReportDateRange.Custom -> {
            val dates = arrayOfNulls<Date>(2)
            configuration.getDateRange(dates, dateRange)
            val dateFormat = DateFormat.getDateInstance(DateFormat.DEFAULT)
            String.format(
                "%s - %s",
                dateFormat.format(dates[0]!!),
                dateFormat.format(dates[1]!!)
            )
        }
    }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DatesSelectDialog(
    dateRange: ReportDateRange,
    startDate: Date,
    endDate: Date,
    onDismiss: () -> Unit,
    onConfirm: (Triple<ReportDateRange, Date, Date>) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var selectedIndex by remember(dateRange) { mutableIntStateOf(dateRange.ordinal) }
    val items = arrayOf(
        R.string.report_settings_dates_month1,
        R.string.report_settings_dates_prev_month,
        R.string.report_settings_dates_months3,
        R.string.report_settings_dates_half_year,
        R.string.report_settings_dates_year,
        R.string.report_settings_dates_fiscal_year,
        R.string.report_settings_dates_custom,
        R.string.report_settings_dates_all_the_time
    )
    val startDateRangeState = rememberUseCaseState(visible = false)
    val endDateRangeState = rememberUseCaseState(visible = false)

    var startDateState by remember {
        mutableStateOf(
            startDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
        )
    }
    var endDateState by remember {
        mutableStateOf(
            endDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate().atStartOfDay().toLocalDate()
        )
    }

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
                            .padding(vertical = 8.dp),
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
                        modifier = Modifier.fillMaxWidth(),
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

                if (selectedIndex == ReportDateRange.Custom.ordinal) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Row(
                            modifier = Modifier
                                .clickable { startDateRangeState.show() }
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
                                .clickable { endDateRangeState.show() }
                                .align(Alignment.Bottom)
                        ) {
                            Text(
                                endDateState.toString(),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Icon(Icons.Default.DateRange, contentDescription = null)
                        }
                    }

                    CalendarDialog(
                        state = startDateRangeState,
                        selection = CalendarSelection.Date(selectedDate = startDateState) {
                            startDateState = it
                        },
                        config = CalendarConfig(monthSelection = true, yearSelection = true)
                    )
                    CalendarDialog(
                        state = endDateRangeState,
                        selection = CalendarSelection.Date(selectedDate = endDateState) {
                            endDateState = it
                        },
                        config = CalendarConfig(monthSelection = true, yearSelection = true)
                    )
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
                            startDateState.toDateWithoutTime(),
                            endDateState.toDateAtEndOfDay()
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
