package ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SyncLicenseComponent(viewModel: SynchronizationPreferencesViewModel) {
    LaunchedEffect(key1 = true) {
        viewModel.licenseStatus.collect {
            Log.d("", "LicenseStatus=$it")
        }
    }
    LicenseStatusComponent {}

    SupportComponent {}
}

@Composable
fun LicenseStatusComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_sync_license_status),
        onClick = onClick
    )
}

@Composable
fun SupportComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_sync_support_request),
        onClick = onClick
    )
}

@Preview
@Composable
private fun PreviewLicenseStatusComponent() {
    AppTheme {
        LicenseStatusComponent {}
    }
}

@Preview
@Composable
private fun PreviewSupportComponent() {
    AppTheme {
        SupportComponent {}
    }
}
