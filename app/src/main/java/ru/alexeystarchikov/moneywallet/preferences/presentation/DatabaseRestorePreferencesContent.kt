package ru.alexeystarchikov.moneywallet.preferences.presentation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DatabaseRestorePreferencesContent() {
    SettingsGroup(
        name = stringResource(id = R.string.prefs_database_section_restoring),
        icon = { Icon(painterResource(id = R.drawable.ic_cloud_download_black_24dp), null) }
    ) {
        val backupContentObserver = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent(),
            onResult = { restoreDatabaseFromUri(it) }
        )
        RestoreComponent(
            onClick = {
                backupContentObserver.launch("*/*")
            }
        )
    }
    PrefsDivider()
}

@Composable
fun RestoreComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_restore),
        description = stringResource(id = R.string.prefs_restore_description),
        onClick = onClick
    )
}

private fun restoreDatabaseFromUri(uri: Uri?) {
    if (uri == null)
        return
}

@Preview
@Composable
private fun PreviewRestoreComponent() {
    AppTheme {
        RestoreComponent(
            onClick = {}
        )
    }
}
