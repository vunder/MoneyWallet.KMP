package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_date_range_24
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.prefs_database_export
import moneywallet.composeapp.generated.resources.prefs_database_export_csv_all_accounts
import moneywallet.composeapp.generated.resources.prefs_database_export_csv_data_format
import moneywallet.composeapp.generated.resources.prefs_database_export_csv_end_date
import moneywallet.composeapp.generated.resources.prefs_database_export_csv_fields_order
import moneywallet.composeapp.generated.resources.prefs_database_export_csv_start_date
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.helpers.fromEpochMilliseconds
import ru.alexeystarchikov.moneywallet.preferences.database.application.ExportToDataViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.CheckboxRow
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
            val startDateText by viewModel.startDate.collectAsState("")
            val endDateText by viewModel.endDate.collectAsState("")
            Column {
                CheckboxRow(
                    name = stringResource(Res.string.prefs_database_export_csv_all_accounts),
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
                        Text(text = stringResource(Res.string.prefs_database_export_csv_fields_order))
                    }
                    FilledTonalButton(onClick = { showDataFormatDialog = true }) {
                        Text(text = stringResource(Res.string.prefs_database_export_csv_data_format))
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
                            text = stringResource(Res.string.prefs_database_export_csv_start_date)
                        )
                        Row {
                            Icon(
                                painterResource(Res.drawable.baseline_date_range_24),
                                contentDescription = null
                            )
                            Text(
                                startDateText,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.clickable { requestEndDate = true }
                    ) {
                        Text(
                            modifier = Modifier.padding(start = 4.dp),
                            text = stringResource(Res.string.prefs_database_export_csv_end_date)
                        )
                        Row {
                            Icon(
                                painterResource(Res.drawable.baseline_date_range_24),
                                contentDescription = null
                            )
                            Text(
                                endDateText,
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
                        val dateFormat by viewModel.dateFormat.collectAsState()
                        val decimalSeparator by viewModel.decimalSeparator.collectAsState()
                        val groupSeparator by viewModel.groupSeparator.collectAsState()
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
                                viewModel.startDateValue.atTime(0, 0)
                                    .toInstant(TimeZone.currentSystemDefault())
                                    .toEpochMilliseconds()
                        )
                        DatePickerDialog(
                            onDismissRequest = { requestStartDate = false },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        requestStartDate = false
                                        viewModel.setStartDate(
                                            LocalDate.fromEpochMilliseconds(
                                                dateState.selectedDateMillis ?: 0
                                            )
                                        )
                                    },
                                    enabled = dateState.selectedDateMillis != null
                                ) {
                                    Text(stringResource(Res.string.dialog_ok))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { requestStartDate = false }) {
                                    Text(stringResource(Res.string.dialog_cancel))
                                }
                            }
                        ) {
                            DatePicker(state = dateState)
                        }
                    }
                    if (requestEndDate) {
                        val dateState = rememberDatePickerState(
                            initialSelectedDateMillis =
                                viewModel.endDateValue.atTime(0, 0)
                                    .toInstant(TimeZone.currentSystemDefault())
                                    .toEpochMilliseconds()
                        )
                        DatePickerDialog(
                            onDismissRequest = { requestEndDate = false },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        requestEndDate = false
                                        viewModel.setEndDate(
                                            LocalDate.fromEpochMilliseconds(
                                                dateState.selectedDateMillis ?: 0
                                            )
                                        )
                                    },
                                    enabled = dateState.selectedDateMillis != null
                                ) {
                                    Text(stringResource(Res.string.dialog_ok))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { requestEndDate = false }) {
                                    Text(stringResource(Res.string.dialog_cancel))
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
                Text(text = stringResource(Res.string.prefs_database_export))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.dialog_cancel))
            }
        }
    )
}
