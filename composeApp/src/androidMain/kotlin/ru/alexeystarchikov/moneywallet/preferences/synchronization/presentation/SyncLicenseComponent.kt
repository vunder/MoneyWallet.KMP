package ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation

import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Support
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.toDate
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncLicenseStatus
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.text.DateFormat
import androidx.core.net.toUri

@Composable
fun SyncLicenseComponent(viewModel: SynchronizationPreferencesViewModel) {
    val signedIn by viewModel.signedInFlow.collectAsState(initial = false)
    val status by viewModel.licenseStatus.collectAsState(initial = SyncLicenseStatus.NoData)
    val localContext = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val canGetLicense by viewModel.canGetLicense.collectAsState(initial = false)

//    var showFreeMonthDialog by remember { mutableStateOf(false) }
//    LaunchedEffect(signedIn, status) {
//        if (signedIn && status == SyncLicenseStatus.Invalid)
//            showFreeMonthDialog = true
//    }
//
//    if (showFreeMonthDialog) {
//        AlertDialog(
//            properties = DialogProperties(dismissOnBackPress = false),
//            title = { Text(stringResource(id = R.string.prefs_sync_free_title)) },
//            text = { Text(stringResource(id = R.string.prefs_sync_free_message)) },
//            dismissButton = {
//                TextButton(onClick = { showFreeMonthDialog = false }) {
//                    Text(stringResource(id = R.string.dialog_cancel))
//                }
//            },
//            confirmButton = {
//                TextButton(onClick = {
//                    showFreeMonthDialog = false
//                    viewModel.getLicenseViaProVersion(localContext)
//                }) {
//                    Text(stringResource(id = R.string.prefs_sync_free_agree))
//                }
//            },
//            onDismissRequest = { showFreeMonthDialog = false }
//        )
//    }

    LicenseStatusComponent(status, enabled = signedIn && canGetLicense) {
        coroutineScope.launch {
            viewModel.refreshLicenseStatus(localContext)
        }
    }

    if (signedIn) {
        SupportComponent {
            coroutineScope.launch {
                val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                    data = "mailto:".toUri()
                    putExtra(Intent.EXTRA_EMAIL, arrayOf("support@money-wallet.net"))
                    putExtra(
                        Intent.EXTRA_SUBJECT,
                        String.format(
                            "#MoneyWallet %s sync license support request",
                            BuildConfig.VERSION_NAME
                        )
                    )
                    val detailsText = viewModel.supportEmailText.first()

                    putExtra(Intent.EXTRA_TEXT, detailsText)
                }
                localContext.startActivity(Intent.createChooser(emailIntent, "Send email..."))
            }
        }
    }
}

@Composable
fun LicenseStatusComponent(status: SyncLicenseStatus, enabled: Boolean, onClick: () -> Unit) {
    SettingsClickable(
        name = when (status) {
            SyncLicenseStatus.NoData -> stringResource(id = R.string.prefs_sync_license_no_data)
            is SyncLicenseStatus.FreeSubscription -> {
                val dateString =
                    DateFormat.getDateInstance(DateFormat.LONG).format(status.expirationDate.toDate())
                stringResource(id = R.string.prefs_sync_license_free_license, dateString)
            }

            is SyncLicenseStatus.Subscription -> {
                val dateString =
                    DateFormat.getDateInstance(DateFormat.LONG).format(status.expirationDate.toDate())
                stringResource(id = R.string.prefs_sync_license_purchased_license, dateString)
            }

            SyncLicenseStatus.InvalidNotApproved -> stringResource(id = R.string.prefs_sync_license_not_approved)
            SyncLicenseStatus.InvalidExpired -> stringResource(id = R.string.prefs_sync_license_expired)
            SyncLicenseStatus.InvalidInactive -> stringResource(id = R.string.prefs_sync_license_not_active)
            SyncLicenseStatus.Invalid -> stringResource(id = R.string.prefs_sync_license_invalid)
        },
        enabled = enabled,
        description = when (status) {
            is SyncLicenseStatus.FreeSubscription -> stringResource(
                id = R.string.prefs_sync_license_purchased_from,
                status.store
            )

            is SyncLicenseStatus.Subscription -> stringResource(
                id = R.string.prefs_sync_license_purchased_from,
                status.store
            )

            else -> null

        },
        onClick = onClick
    )
}

@Composable
fun SupportComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_sync_support_request),
        icon = {
            Icon(
                Icons.Default.Support,
                contentDescription = null
            )
        },
        onClick = onClick
    )
}

@Preview
@Composable
private fun PreviewLicenseStatusComponent_NoData() {
    AppTheme {
        LicenseStatusComponent(SyncLicenseStatus.NoData, true) {}
    }
}

@Preview
@Composable
private fun PreviewLicenseStatusComponent_NoData_Disabled() {
    AppTheme {
        LicenseStatusComponent(SyncLicenseStatus.NoData, false) {}
    }
}

@Preview
@Composable
private fun PreviewLicenseStatusComponent_FreeSubscription() {
    AppTheme {
        LicenseStatusComponent(SyncLicenseStatus.FreeSubscription(currentLocalDateTime(), "Goo"), true) {}
    }
}

@Preview
@Composable
private fun PreviewLicenseStatusComponent_Subscription() {
    AppTheme {
        LicenseStatusComponent(SyncLicenseStatus.Subscription(currentLocalDateTime(), "Foo"), true) {}
    }
}

@Preview
@Composable
private fun PreviewLicenseStatusComponent_InvalidNotApproved() {
    AppTheme {
        LicenseStatusComponent(SyncLicenseStatus.InvalidNotApproved, true) {}
    }
}

@Preview
@Composable
private fun PreviewLicenseStatusComponent_InvalidExpired() {
    AppTheme {
        LicenseStatusComponent(SyncLicenseStatus.InvalidExpired, true) {}
    }
}

@Preview
@Composable
private fun PreviewLicenseStatusComponent_InvalidInactive() {
    AppTheme {
        LicenseStatusComponent(SyncLicenseStatus.InvalidInactive, true) {}
    }
}

@Preview
@Composable
private fun PreviewLicenseStatusComponent_Invalid() {
    AppTheme {
        LicenseStatusComponent(SyncLicenseStatus.Invalid, true) {}
    }
}

@Preview
@Composable
private fun PreviewSupportComponent() {
    AppTheme {
        SupportComponent {}
    }
}
