package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptScanStatus

@Composable
fun ReceiptScanResultHandler(status: State<ReceiptScanStatus>, onNavigateToFnsLogin: () -> Unit) {
    val localContext = LocalContext.current
    val host = LocalSnackbarHostState.current
    val coroutineScope = rememberCoroutineScope()

    val show = { message: String ->
        coroutineScope.launch {
            host.showSnackbar(
                message = message,
                duration = SnackbarDuration.Long
            )
        }
    }

    when (val value = status.value) {
        ReceiptScanStatus.None -> host.currentSnackbarData?.dismiss()
        ReceiptScanStatus.NOP -> {}
        ReceiptScanStatus.GettingSplits -> show("Получение данных чека...")
        is ReceiptScanStatus.ReceiptError -> show(
            localContext.getString(R.string.qrcode_error) + "\n" + value.error.getError(localContext)
        )

        ReceiptScanStatus.LoginDataError -> {
            LaunchedEffect(Unit) {
                coroutineScope.launch {
                    val snackbarResult = host.showSnackbar(
                        message = localContext.getString(R.string.receipt_no_fns_login_title) + "\n" +
                                localContext.getString(R.string.receipt_no_fns_login_message),
                        actionLabel = localContext.getString(R.string.prefs_trn_scan_receipt_fns_login),
                        withDismissAction = true,
                        duration = SnackbarDuration.Long
                    )
                    if (snackbarResult == SnackbarResult.ActionPerformed) {
                        onNavigateToFnsLogin()
                    }
                }
            }
        }

        is ReceiptScanStatus.SignInError -> show(
            localContext.getString(R.string.receipt_error_title) + "\n" +
                    localContext.getString(
                        R.string.receipt_error_login,
                        value.error.getMessage(localContext)
                    )
        )

        is ReceiptScanStatus.GettingTicketError -> show(
            localContext.getString(R.string.receipt_error_title) + "\n" +
                    localContext.getString(
                        R.string.receipt_error_ticket,
                        value.error.getMessage(localContext)
                    )
        )

        ReceiptScanStatus.ReceiptNotFoundError -> show(
            localContext.getString(R.string.receipt_not_found_title) + "\n" +
                    localContext.getString(R.string.receipt_not_found_message)
        )

        is ReceiptScanStatus.GettingReceiptError -> show(
            localContext.getString(R.string.receipt_error_title) + "\n" +
                    localContext.getString(
                        R.string.receipt_error_details,
                        value.error.getMessage(localContext)
                    )
        )

        ReceiptScanStatus.ReceiptNoDataError -> show(
            localContext.getString(R.string.receipt_no_data_title) + "\n" +
                    localContext.getString(R.string.receipt_no_data_message)
        )
    }
}