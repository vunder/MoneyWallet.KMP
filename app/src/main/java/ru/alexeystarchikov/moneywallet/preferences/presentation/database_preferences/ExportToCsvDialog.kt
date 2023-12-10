package ru.alexeystarchikov.moneywallet.preferences.presentation.database_preferences

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.maxkeppeker.sheets.core.models.base.rememberUseCaseState
import com.maxkeppeler.sheets.calendar.CalendarDialog
import com.maxkeppeler.sheets.calendar.models.CalendarConfig
import com.maxkeppeler.sheets.calendar.models.CalendarSelection
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.presentation.CheckboxRow
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportToCsvDialog(startDate: LocalDate, endDate: LocalDate, onDismiss: () -> Unit) {
    var allAccounts by remember { mutableStateOf(true) }
    val startDateRangeState = rememberUseCaseState(visible = false)
    val endDateRangeState = rememberUseCaseState(visible = false)
    var startDateState by remember { mutableStateOf(startDate) }
    var endDateState by remember { mutableStateOf(endDate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Column {
                CheckboxRow(
                    name = stringResource(id = R.string.prefs_database_export_csv_all_accounts),
                    checked = allAccounts,
                    onCheckedChange = { allAccounts = it }
                )

                Spacer(modifier = Modifier.size(16.dp))

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = stringResource(id = R.string.AccountText))
                        Text(text = "$123.54")
                    }
                    FilledTonalButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { /*TODO*/ }
                    ) {
                        Text(
                            modifier = Modifier.fillMaxWidth(),
                            text = "<account>",
                            textAlign = TextAlign.Start
                        )
                    }
                }

                Spacer(modifier = Modifier.size(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    FilledTonalButton(onClick = { /*TODO*/ }) {
                        Text(text = stringResource(id = R.string.prefs_database_export_csv_fields_order))
                    }
                    FilledTonalButton(onClick = { /*TODO*/ }) {
                        Text(text = stringResource(id = R.string.prefs_database_export_csv_data_format))
                    }
                }

                Spacer(modifier = Modifier.size(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .clickable { startDateRangeState.show() }
                    ) {
                        Text(
                            modifier = Modifier.padding(start = 4.dp),
                            text = stringResource(id = R.string.prefs_database_export_csv_start_date)
                        )
                        Row {
                            Icon(Icons.Default.DateRange, contentDescription = null)
                            Text(
                                startDateState.toString(),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.clickable { endDateRangeState.show() }
                    ) {
                        Text(
                            modifier = Modifier.padding(start = 4.dp),
                            text = stringResource(id = R.string.prefs_database_export_csv_end_date)
                        )
                        Row {
                            Icon(Icons.Default.DateRange, contentDescription = null)
                            Text(
                                endDateState.toString(),
                                style = MaterialTheme.typography.bodyLarge
                            )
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
        confirmButton = {
            TextButton(onClick = { /*TODO*/ }) {
                Text(text = stringResource(id = R.string.prefs_database_export))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.dialog_cancel))
            }
        }
    )
}

@Preview
@Composable
private fun PreviewExportToCsv() {
    AppTheme {
        ExportToCsvDialog(
            startDate = LocalDate.now().minusDays(1),
            endDate = LocalDate.now().plusDays(2),
            onDismiss = {}
        )
    }
}
