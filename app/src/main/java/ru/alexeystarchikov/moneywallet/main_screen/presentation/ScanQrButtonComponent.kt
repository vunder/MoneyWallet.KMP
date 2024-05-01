package ru.alexeystarchikov.moneywallet.main_screen.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import ru.alexeystarchikov.moneywallet.LocalBillingHelper
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.startScanQrCode
import ru.alexeystarchikov.moneywallet.main_screen.application.MainViewModel

@Composable
fun ScanQrButtonComponent(viewModel: MainViewModel) {
    var purchaseProForQrDialog by remember { mutableStateOf(false) }
    if (purchaseProForQrDialog) {
        AlertDialog(
            title = { Text(stringResource(id = R.string.prefs_purchase_unlock_title)) },
            text = { Text(stringResource(id = R.string.qrcode_not_available_in_free_version)) },
            onDismissRequest = { purchaseProForQrDialog = false },
            confirmButton = {
                val billingHelper = LocalBillingHelper.current
                val localContext = LocalContext.current
                TextButton(onClick = {
                    purchaseProForQrDialog = false
                    billingHelper.setOnPurchaseListener {
                        viewModel.fulfillProVersion(it)
                        if (it)
                            startScanQrCode(localContext as FragmentActivity)
                    }.also { it.purchaseProVersion() }
                }) {
                    Text(stringResource(id = R.string.dialog_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { purchaseProForQrDialog = false }) {
                    Text(stringResource(id = R.string.dialog_no))
                }
            }
        )
    }

    var noAccountsDialog by remember { mutableStateOf(false) }
    if (noAccountsDialog) {
        AlertDialog(
            title = { Text(stringResource(id = R.string.transaction_create_title)) },
            text = { Text(stringResource(id = R.string.transaction_cannot_create_without_accounts)) },
            onDismissRequest = { noAccountsDialog = false },
            confirmButton = {
                TextButton(onClick = { noAccountsDialog = false }) {
                    Text(stringResource(id = R.string.dialog_ok))
                }
            }
        )
    }

    val showQr by viewModel.showQrScanIcon.collectAsState()
    val localContext = LocalContext.current

    if (showQr) {
        IconButton(onClick = {
            if (viewModel.isNotProVersion())
                purchaseProForQrDialog = true
            else if (viewModel.hasNoAccounts())
                noAccountsDialog = true
            else
                startScanQrCode(localContext as FragmentActivity)
        }) {
            Icon(
                Icons.Default.QrCodeScanner,
                stringResource(id = R.string.qrcode_scan)
            )
        }
    }
}
