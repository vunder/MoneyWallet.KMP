package ru.alexeystarchikov.moneywallet.Reports.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ConfirmStatus

@Composable
fun getReportConfirmStatusSettingsValue(status: ConfirmStatus): String =
    when (status) {
        ConfirmStatus.AnyTransaction -> stringResource(R.string.report_settings_transaction_confirmation_status_any_transaction)
        ConfirmStatus.ConfirmedTransactions -> stringResource(R.string.report_settings_transaction_confirmation_status_confirmed_transactions)
        ConfirmStatus.NotConfirmedTransactions -> stringResource(R.string.report_settings_transaction_confirmation_status_not_confirmed_transactions)
    }
