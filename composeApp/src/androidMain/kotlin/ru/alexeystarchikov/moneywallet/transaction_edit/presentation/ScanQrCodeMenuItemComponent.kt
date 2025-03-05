package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.application.ScanQrCodeViewModel
import ru.alexeystarchikov.moneywallet.helpers.startScanQrCode
import ru.alexeystarchikov.moneywallet.presentation.dialogs.NoAccountsDialog
import ru.alexeystarchikov.moneywallet.transactions.presentation.ContextMenuText

@Composable
fun ScanQrCodeMenuItemComponent(viewModel: ScanQrCodeViewModel, onClick: () -> Unit) {
    var noAccountsDialog by remember { mutableStateOf(false) }
    if (noAccountsDialog) {
        NoAccountsDialog { noAccountsDialog = false }
    }

    val showQr by viewModel.showQrScanIcon.collectAsState()
    val localContext = LocalContext.current

    if (showQr) {
        DropdownMenuItem(
            text = { ContextMenuText(stringResource(id = R.string.qrcode_scan)) },
            onClick = {
                onClick()
                if (viewModel.hasNoAccounts())
                    noAccountsDialog = true
                else
                    startScanQrCode(localContext as FragmentActivity)
            }
        )
    }
}