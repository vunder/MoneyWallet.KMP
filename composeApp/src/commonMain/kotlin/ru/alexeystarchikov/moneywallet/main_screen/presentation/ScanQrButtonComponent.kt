package ru.alexeystarchikov.moneywallet.main_screen.presentation

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_qr_code_scanner_24
import moneywallet.composeapp.generated.resources.qrcode_scan
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.helpers.ScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.presentation.dialogs.NoAccountsDialog

@Composable
fun ScanQrButtonComponent(showQrButton: Boolean, hasNoAccounts: Boolean) {
    var noAccountsDialog by remember { mutableStateOf(false) }
    if (noAccountsDialog) {
        NoAccountsDialog { noAccountsDialog = false }
    }

    if (showQrButton) {
        val scanQrCodeLauncher = koinInject<ScanQrCodeLauncher>()
        IconButton(onClick = {
            if (hasNoAccounts)
                noAccountsDialog = true
            else
                scanQrCodeLauncher.startScanQrCode()
        }) {
            Icon(
                painterResource(Res.drawable.baseline_qr_code_scanner_24),
                stringResource(Res.string.qrcode_scan)
            )
        }
    }
}
