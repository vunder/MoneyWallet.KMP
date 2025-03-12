package ru.alexeystarchikov.moneywallet.main_screen.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.startScanQrCode
import ru.alexeystarchikov.moneywallet.presentation.dialogs.NoAccountsDialog

@Composable
fun ScanQrButtonComponent(showQrButton: Boolean, hasNoAccounts: Boolean) {
    var noAccountsDialog by remember { mutableStateOf(false) }
    if (noAccountsDialog) {
        NoAccountsDialog { noAccountsDialog = false }
    }

    val localContext = LocalContext.current

    if (showQrButton) {
        IconButton(onClick = {
            if (hasNoAccounts)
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
