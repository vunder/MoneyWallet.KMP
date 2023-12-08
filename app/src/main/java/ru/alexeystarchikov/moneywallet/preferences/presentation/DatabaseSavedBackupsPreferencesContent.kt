package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.application.DatabasePreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DatabaseSavedBackupsPreferencesContent() {
    val viewModel: DatabasePreferencesViewModel = hiltViewModel()
    viewModel.refreshSavedBackups(LocalContext.current)
    val savedBackups by viewModel.savedBackups.collectAsState()

    if (savedBackups.isNotEmpty()) {
        SettingsGroup(
            name = stringResource(id = R.string.prefs_database_saved_backups),
            description = stringResource(
                id = R.string.prefs_database_saved_backups_description,
                savedBackups.size
            ),
            icon = { Icon(painterResource(id = R.drawable.ic_file_copy_black_24dp), null) }
        ) {
            savedBackups.forEach {
                SavedBackupComponent(
                    name = it.filename,
                    size = it.length / 1024f,
                    onClick = {
                    }
                )
            }
        }
        PrefsDivider()
    }
}

@Composable
fun SavedBackupComponent(name: String, size: Float, onClick: () -> Unit) {
    SettingsClickable(
        name = name,
        description = stringResource(id = R.string.prefs_database_saved_backups_file, size),
        onClick = onClick
    )
}

@Preview
@Composable
private fun PreviewSavedBackupComponent() {
    AppTheme {
        SavedBackupComponent(
            name = "SavedBackupSavedBackup-2023-12-05-19-12-21-auto",
            size = 1904.3264f,
            onClick = {}
        )
    }
}
