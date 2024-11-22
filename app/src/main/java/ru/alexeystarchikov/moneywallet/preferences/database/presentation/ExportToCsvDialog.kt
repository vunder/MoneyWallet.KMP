package ru.alexeystarchikov.moneywallet.preferences.database.presentation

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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.database.application.ExportToDataViewModel
import ru.alexeystarchikov.moneywallet.preferences.transactions.presentation.CheckboxRow
import ru.alexeystarchikov.moneywallet.presentation.ui.AccountFieldComponent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportToCsvDialog(
    viewModel: ExportToDataViewModel,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val allAccounts by viewModel.allAccounts.collectAsState()
    var requestStartDate by remember { mutableStateOf(false) }
    var requestEndDate by remember { mutableStateOf(false) }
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
                    val accounts by viewModel.accounts.collectAsState()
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
                            .clickable { requestStartDate = true }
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
                        modifier = Modifier.clickable { requestEndDate = true }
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
                        val fieldsOrder by viewModel.fieldsOrder.collectAsState(emptyList())
                        ExportFieldsOrderDialog(
                            fields = fieldsOrder,
                            onConfirm = {
                                showFieldsOrderDialog = false
                                viewModel.setFieldsOrder(it)
                            },
                            onDismiss = { showFieldsOrderDialog = false }
                        )
                    }
                    if (showDataFormatDialog) {
                        val dateFormat by viewModel.dateFormat.collectAsState("")
                        val decimalSeparator by viewModel.decimalSeparator.collectAsState("")
                        val groupSeparator by viewModel.groupSeparator.collectAsState("")
                        ExportDataFormatDialog(
                            dateFormat = dateFormat,
                            decimalSeparator = decimalSeparator,
                            groupSeparator = groupSeparator,
                            onConfirm = { format, decimal, group ->
                                showDataFormatDialog = false
                                viewModel.setDateFormat(format)
                                viewModel.setDecimalSeparator(decimal)
                                viewModel.setGroupSeparator(group)
                            },
                            onDismiss = { showDataFormatDialog = false }
                        )
                    }
                    if (requestStartDate) {
                        val dateState = rememberDatePickerState(
                            initialSelectedDateMillis =
                            viewModel.startDate.atTime(0, 0)
                                .toInstant(TimeZone.currentSystemDefault())
                                .toEpochMilliseconds()
                        )
                        DatePickerDialog(
                            onDismissRequest = { requestStartDate = false },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        requestStartDate = false
                                        viewModel.startDate = Instant.fromEpochMilliseconds(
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
                        val dateState = rememberDatePickerState(
                            initialSelectedDateMillis =
                            viewModel.endDate.atTime(0, 0)
                                .toInstant(TimeZone.currentSystemDefault())
                                .toEpochMilliseconds()
                        )
                        DatePickerDialog(
                            onDismissRequest = { requestEndDate = false },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        requestEndDate = false
                                        viewModel.endDate = Instant.fromEpochMilliseconds(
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
        confirmButton = {
            TextButton(onClick = onConfirm) {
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
