package ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_support_24
import moneywallet.composeapp.generated.resources.prefs_sync_license_expired
import moneywallet.composeapp.generated.resources.prefs_sync_license_free_license
import moneywallet.composeapp.generated.resources.prefs_sync_license_invalid
import moneywallet.composeapp.generated.resources.prefs_sync_license_no_data
import moneywallet.composeapp.generated.resources.prefs_sync_license_not_active
import moneywallet.composeapp.generated.resources.prefs_sync_license_not_approved
import moneywallet.composeapp.generated.resources.prefs_sync_license_purchased_from
import moneywallet.composeapp.generated.resources.prefs_sync_license_purchased_license
import moneywallet.composeapp.generated.resources.prefs_sync_support_request
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncLicenseStatus
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SyncLicenseComponent(viewModel: SynchronizationPreferencesViewModel) {
    val signedIn by viewModel.signedInFlow.collectAsState(initial = false)
//    val status by viewModel.licenseStatus.collectAsState(initial = SyncLicenseStatus.NoData)
//    val canGetLicense by viewModel.canGetLicense.collectAsState(initial = false)

//    var showFreeMonthDialog by remember { mutableStateOf(false) }
//    LaunchedEffect(signedIn, status) {
//        if (signedIn && status == SyncLicenseStatus.Invalid)
//            showFreeMonthDialog = true
//    }
//
//    if (showFreeMonthDialog) {
//        AlertDialog(
//            properties = DialogProperties(dismissOnBackPress = false),
//            title = { Text(stringResource(Res.string.prefs_sync_free_title)) },
//            text = { Text(stringResource(Res.string.prefs_sync_free_message)) },
//            dismissButton = {
//                TextButton(onClick = { showFreeMonthDialog = false }) {
//                    Text(stringResource(Res.string.dialog_cancel))
//                }
//            },
//            confirmButton = {
//                TextButton(onClick = {
//                    showFreeMonthDialog = false
//                    viewModel.getLicenseViaProVersion(localContext)
//                }) {
//                    Text(stringResource(Res.string.prefs_sync_free_agree))
//                }
//            },
//            onDismissRequest = { showFreeMonthDialog = false }
//        )
//    }

//    LicenseStatusComponent(status, enabled = signedIn && canGetLicense) {
//        viewModel.refreshLicenseStatus()
//    }

    if (signedIn) {
        SupportComponent {
            viewModel.emailToSupport()
        }
    }
}

@Composable
fun LicenseStatusComponent(status: SyncLicenseStatus, enabled: Boolean, onClick: () -> Unit) {
    val format = remember {
        LocalDateTime.Format {
            day(Padding.NONE)
            char(' ')
            monthName(MonthNames(currentPlatform.getMonthNames()))
            char(' ')
            year()
        }
    }
    SettingsClickable(
        name = when (status) {
            SyncLicenseStatus.NoData -> stringResource(Res.string.prefs_sync_license_no_data)
            is SyncLicenseStatus.FreeSubscription -> {
                val dateString = format.format(status.expirationDate)
                stringResource(Res.string.prefs_sync_license_free_license, dateString)
            }

            is SyncLicenseStatus.Subscription -> {
                val dateString = format.format(status.expirationDate)
                stringResource(Res.string.prefs_sync_license_purchased_license, dateString)
            }

            SyncLicenseStatus.InvalidNotApproved -> stringResource(Res.string.prefs_sync_license_not_approved)
            SyncLicenseStatus.InvalidExpired -> stringResource(Res.string.prefs_sync_license_expired)
            SyncLicenseStatus.InvalidInactive -> stringResource(Res.string.prefs_sync_license_not_active)
            SyncLicenseStatus.Invalid -> stringResource(Res.string.prefs_sync_license_invalid)
        },
        enabled = enabled,
        description = when (status) {
            is SyncLicenseStatus.FreeSubscription -> stringResource(
                Res.string.prefs_sync_license_purchased_from,
                status.store
            )

            is SyncLicenseStatus.Subscription -> stringResource(
                Res.string.prefs_sync_license_purchased_from,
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
        name = stringResource(Res.string.prefs_sync_support_request),
        icon = {
            Icon(
                painterResource(Res.drawable.baseline_support_24),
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
        LicenseStatusComponent(
            SyncLicenseStatus.FreeSubscription(currentLocalDateTime(), "Goo"),
            true
        ) {}
    }
}

@Preview
@Composable
private fun PreviewLicenseStatusComponent_Subscription() {
    AppTheme {
        LicenseStatusComponent(
            SyncLicenseStatus.Subscription(currentLocalDateTime(), "Foo"),
            true
        ) {}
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
