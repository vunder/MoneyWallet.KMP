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
fun DatabaseSavedBackupsPreferencesContent() {
    SettingsGroup(
        name = stringResource(id = R.string.prefs_database_saved_backups),
        icon = { Icon(painterResource(id = R.drawable.ic_file_copy_black_24dp), null) }
    ) {
        SavedBackupsComponent(
            onClick = {
            }
        )
    }
    PrefsDivider()
}

@Composable
fun SavedBackupsComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_restore),
        description = stringResource(id = R.string.prefs_restore_description),
        onClick = onClick
    )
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
