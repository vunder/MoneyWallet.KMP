package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.qrcode_scan
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.helpers.ScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.presentation.ContextMenuText
import ru.alexeystarchikov.moneywallet.presentation.dialogs.NoAccountsDialog

@Composable
fun ScanQrCodeMenuItemComponent(
    showQrButton: Boolean,
    hasNoAccounts: Boolean,
    onClick: () -> Unit
) {
    var noAccountsDialog by remember { mutableStateOf(false) }
    if (noAccountsDialog) {
        NoAccountsDialog { noAccountsDialog = false }
    }

    if (showQrButton) {
        val scanQrCodeLauncher = koinInject<ScanQrCodeLauncher>()
        DropdownMenuItem(
            text = { ContextMenuText(stringResource(Res.string.qrcode_scan)) },
            onClick = {
                onClick()
                if (hasNoAccounts)
                    noAccountsDialog = true
                else
                    scanQrCodeLauncher.startScanQrCode()
            }
        )
    }
}