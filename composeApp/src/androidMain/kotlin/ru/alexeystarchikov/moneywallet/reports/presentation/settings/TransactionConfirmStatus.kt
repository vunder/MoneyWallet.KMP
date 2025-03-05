package ru.alexeystarchikov.moneywallet.reports.presentation.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel
import ru.alexeystarchikov.moneywallet.reports.models.ConfirmStatus

@Composable
fun getReportConfirmStatusSettingsValue(viewModel: ReportSettingsViewModel): String {
    val status by viewModel.confirmationStatus.collectAsState(initial = ConfirmStatus.AnyTransaction)
    return when (status) {
        ConfirmStatus.AnyTransaction -> stringResource(R.string.report_settings_transaction_confirmation_status_any_transaction)
        ConfirmStatus.ConfirmedTransactions -> stringResource(R.string.report_settings_transaction_confirmation_status_confirmed_transactions)
        ConfirmStatus.NotConfirmedTransactions -> stringResource(R.string.report_settings_transaction_confirmation_status_not_confirmed_transactions)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmStatusSelectDialog(
    selectedItem: ConfirmStatus,
    onSelect: (ConfirmStatus?) -> Unit
) {
    val items = remember {
        mapOf(
            ConfirmStatus.AnyTransaction to R.string.report_settings_transaction_confirmation_status_any_transaction,
            ConfirmStatus.ConfirmedTransactions to R.string.report_settings_transaction_confirmation_status_confirmed_transactions,
            ConfirmStatus.NotConfirmedTransactions to R.string.report_settings_transaction_confirmation_status_not_confirmed_transactions,
        )
    }
    BasicAlertDialog(onDismissRequest = { onSelect(null) }) {
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    style = MaterialTheme.typography.headlineSmall,
                    text = stringResource(id = R.string.report_settings_transaction_confirmation_status)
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
