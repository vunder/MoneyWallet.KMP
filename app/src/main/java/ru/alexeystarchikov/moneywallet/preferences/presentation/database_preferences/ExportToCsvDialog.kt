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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.maxkeppeker.sheets.core.models.base.rememberUseCaseState
import com.maxkeppeler.sheets.calendar.CalendarDialog
import com.maxkeppeler.sheets.calendar.models.CalendarConfig
import com.maxkeppeler.sheets.calendar.models.CalendarSelection
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.application.ExportToCsvViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.CheckboxRow
import ru.alexeystarchikov.moneywallet.presentation.ui.AccountFieldComponent
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportToCsvDialog(onDismiss: () -> Unit) {
    val viewModel: ExportToCsvViewModel = hiltViewModel()
    val allAccounts by viewModel.allAccounts.collectAsState()
    val startDateRangeState = rememberUseCaseState(visible = false)
    val endDateRangeState = rememberUseCaseState(visible = false)
    var showFieldsOrderDialog by remember { mutableStateOf(false) }
    var showDataFormatDialog by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Column {
                CheckboxRow(
                    name = stringResource(id = R.string.prefs_database_export_csv_all_accounts),
                    checked = allAccounts,
                    onCheckedChange = { viewModel.setAllAccounts(it) }
                )

                if (!allAccounts) {
                    val accounts by viewModel.accounts.collectAsState(initial = emptyList())
                    val selectedAccount by viewModel.selectedAccount.collectAsState()

                    Spacer(modifier = Modifier.size(16.dp))

                    AccountFieldComponent(
                        selectedAccount = selectedAccount,
                        accounts = accounts,
                        onSelect = viewModel::setSelectedAccount
                    )
                }

                Spacer(modifier = Modifier.size(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    FilledTonalButton(onClick = { showFieldsOrderDialog = true }) {
                        Text(text = stringResource(id = R.string.prefs_database_export_csv_fields_order))
                    }
                    FilledTonalButton(onClick = { showDataFormatDialog = true }) {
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
                                viewModel.startDate.toString(),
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
                                viewModel.endDate.toString(),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }

                    if (showFieldsOrderDialog) {
                        ExportFieldsOrderDialog(
                            fields = viewModel.fieldsOrder,
                            onConfirm = {
                                showFieldsOrderDialog = false
                                viewModel.fieldsOrder = it
                            },
                            onDismiss = { showFieldsOrderDialog = false }
                        )
                    }
                    if (showDataFormatDialog) {
                        ExportDataFormatDialog(
                            dateFormat = viewModel.dateFormat,
                            decimalSeparator = viewModel.decimalSeparator,
                            groupSeparator = viewModel.groupSeparator,
                            onConfirm = { format, decimal, group ->
                                showDataFormatDialog = false
                                viewModel.dateFormat = format
                                viewModel.decimalSeparator = decimal
                                viewModel.groupSeparator = group
                            },
                            onDismiss = { showDataFormatDialog = false }
                        )
                    }
                    CalendarDialog(
                        state = startDateRangeState,
                        selection = CalendarSelection.Date(selectedDate = viewModel.startDate) {
                            viewModel.startDate = it
                        },
                        config = CalendarConfig(monthSelection = true, yearSelection = true)
                    )
                    CalendarDialog(
                        state = endDateRangeState,
                        selection = CalendarSelection.Date(selectedDate = viewModel.endDate) {
                            viewModel.endDate = it
                        },
                        config = CalendarConfig(monthSelection = true, yearSelection = true)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
            }) {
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
            onDismiss = {}
        )
    }
}
