package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_trn_scan_receipt_fns_login
import moneywallet.composeapp.generated.resources.qrcode_error
import moneywallet.composeapp.generated.resources.receipt_error_details
import moneywallet.composeapp.generated.resources.receipt_error_login
import moneywallet.composeapp.generated.resources.receipt_error_ticket
import moneywallet.composeapp.generated.resources.receipt_error_title
import moneywallet.composeapp.generated.resources.receipt_no_data_message
import moneywallet.composeapp.generated.resources.receipt_no_data_title
import moneywallet.composeapp.generated.resources.receipt_no_fns_login_message
import moneywallet.composeapp.generated.resources.receipt_no_fns_login_title
import moneywallet.composeapp.generated.resources.receipt_not_found_message
import moneywallet.composeapp.generated.resources.receipt_not_found_title
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptScanStatus

@Composable
fun ReceiptScanResultHandler(status: State<ReceiptScanStatus>, onNavigateToFnsLogin: () -> Unit) {
    val host = LocalSnackbarHostState.current
    val coroutineScope = rememberCoroutineScope()

    val show = { message: String ->
        coroutineScope.launch {
            host.showSnackbar(
                message = message,
                duration = SnackbarDuration.Long
            )
        }
        Unit
    }

    when (val value = status.value) {
        ReceiptScanStatus.None -> host.currentSnackbarData?.dismiss()
        ReceiptScanStatus.NOP -> {}
        ReceiptScanStatus.GettingSplits -> show("Получение данных чека...")
        is ReceiptScanStatus.ReceiptError -> show(
            stringResource(Res.string.qrcode_error) + "\n" + value.error.getErrorComposable()
        )

        ReceiptScanStatus.LoginDataError -> {
            LaunchedEffect(Unit) {
                coroutineScope.launch {
                    val snackbarResult = host.showSnackbar(
                        message = getString(Res.string.receipt_no_fns_login_title) + "\n" +
                                getString(Res.string.receipt_no_fns_login_message),
                        actionLabel = getString(Res.string.prefs_trn_scan_receipt_fns_login),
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
            stringResource(Res.string.receipt_error_title) + "\n" +
                    stringResource(
                        Res.string.receipt_error_login,
                        value.error.getMessageComposable()
                    )
        )

        is ReceiptScanStatus.GettingTicketError -> show(
            stringResource(Res.string.receipt_error_title) + "\n" +
                    stringResource(
                        Res.string.receipt_error_ticket,
                        value.error.getMessageComposable()
                    )
        )

        ReceiptScanStatus.ReceiptNotFoundError -> show(
            stringResource(Res.string.receipt_not_found_title) + "\n" +
                    stringResource(Res.string.receipt_not_found_message)
        )

        is ReceiptScanStatus.GettingReceiptError -> show(
            stringResource(Res.string.receipt_error_title) + "\n" +
                    stringResource(
                        Res.string.receipt_error_details,
                        value.error.getMessageComposable()
                    )
        )

        ReceiptScanStatus.ReceiptNoDataError -> show(
            stringResource(Res.string.receipt_no_data_title) + "\n" +
                    stringResource(Res.string.receipt_no_data_message)
        )
    }
}
