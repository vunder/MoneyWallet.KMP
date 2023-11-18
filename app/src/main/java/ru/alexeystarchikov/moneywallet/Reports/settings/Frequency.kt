package ru.alexeystarchikov.moneywallet.Reports.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency

@Composable
fun getReportFrequencySettingsValue(value: ReportFrequency) =
    stringResource(
        when (value) {
            ReportFrequency.Day -> R.string.report_settings_report_frequency_day
            ReportFrequency.Week -> R.string.report_settings_report_frequency_week
            ReportFrequency.Month -> R.string.report_settings_report_frequency_month
            ReportFrequency.Year -> R.string.report_settings_report_frequency_year
            ReportFrequency.CustomYear -> R.string.report_settings_report_frequency_custom_year
        }
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportFrequencySelectDialog(
    selectedItem: ReportFrequency,
    onSelect: (ReportFrequency?) -> Unit
) {
    // Custom Year
//    if (selectedIndex == ReportDateRange.CustomYear.ordinal) {
//        var yearMonthSelectorExpanded by remember { mutableStateOf(false) }
//
//        Box(modifier = Modifier
//            .fillMaxWidth()
//            .clickable { yearMonthSelectorExpanded = true }
//        ) {
//            val formatter = SimpleDateFormat("LLLL", Locale.getDefault())
//            Column(modifier = Modifier.fillMaxWidth()) {
//                Text(
//                    text = stringResource(id = R.string.report_settings_dates_custom_year_month_name),
//                    style = MaterialTheme.typography.labelMedium
//                )
//                Text(
//                    text = formatter.format(startDateState.toDateWithoutTime()),
//                    style = MaterialTheme.typography.bodyLarge
//                )
//            }
//
//            if (yearMonthSelectorExpanded) {
//                DropdownMenu(
//                    expanded = yearMonthSelectorExpanded,
//                    onDismissRequest = { yearMonthSelectorExpanded = false }
//                ) {
//                    Month.values().forEach {
//                        DropdownMenuItem(
//                            text = {
//                                Text(
//                                    formatter.format(
//                                        startDateState
//                                            .withMonth(it.value)
//                                            .toDateWithoutTime()
//                                    )
//                                )
//                            },
//                            onClick = {
//                                startDateState = YearMonth.now().withMonth(it.value)
//                                    .atStartOfMonth()
//                                yearMonthSelectorExpanded = false
//                            })
//                    }
//                }
//            }
//        }
//    }

    val items = remember {
        mapOf(
            ReportFrequency.Day to R.string.report_settings_report_frequency_day,
            ReportFrequency.Week to R.string.report_settings_report_frequency_week,
            ReportFrequency.Month to R.string.report_settings_report_frequency_month,
            ReportFrequency.Year to R.string.report_settings_report_frequency_year,
            ReportFrequency.CustomYear to R.string.report_settings_report_frequency_custom_year
        )
    }
    AlertDialog(onDismissRequest = { onSelect(null) }) {
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    style = MaterialTheme.typography.headlineSmall,
                    text = stringResource(id = R.string.report_settings_report_frequency)
                )
                items.forEach { (value, stringId) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = value == selectedItem,
                                enabled = value != selectedItem,
                                onClick = { onSelect(value) },
                                role = Role.RadioButton
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = value == selectedItem,
                            onClick = null
                        )
                        Text(
                            modifier = Modifier.padding(start = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            text = stringResource(id = stringId)
                        )
                    }
                }
            }
        }
    }
}
