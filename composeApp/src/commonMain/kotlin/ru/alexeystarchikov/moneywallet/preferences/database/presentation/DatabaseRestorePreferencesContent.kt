package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.size
import io.github.vinceglb.filekit.source
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_cloud_download_24
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.prefs_restore_contact_support
import moneywallet.composeapp.generated.resources.prefs_restore_restore_error_corrupted
import moneywallet.composeapp.generated.resources.prefs_restore_restore_error_decryption_failed
import moneywallet.composeapp.generated.resources.prefs_restore_restore_error_insufficient_storage
import moneywallet.composeapp.generated.resources.prefs_restore_restore_error_no_access
import moneywallet.composeapp.generated.resources.prefs_database_section_restoring
import moneywallet.composeapp.generated.resources.prefs_restore
import moneywallet.composeapp.generated.resources.prefs_restore_description
import moneywallet.composeapp.generated.resources.prefs_restore_restore_error
import moneywallet.composeapp.generated.resources.prefs_restore_restore_error_database_create
import moneywallet.composeapp.generated.resources.prefs_restore_restore_error_database_helper
import moneywallet.composeapp.generated.resources.prefs_restore_restore_error_database_query
import moneywallet.composeapp.generated.resources.prefs_restore_restore_error_incompatible
import moneywallet.composeapp.generated.resources.prefs_restore_restore_error_input_is_empty
import moneywallet.composeapp.generated.resources.prefs_restore_restore_error_not_sqlite
import moneywallet.composeapp.generated.resources.prefs_restore_restore_error_run_migration
import moneywallet.composeapp.generated.resources.prefs_restore_restore_error_unknown
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.preferences.database.application.DatabasePreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DatabaseRestorePreferencesContent() {
    SettingsGroup(
        name = stringResource(Res.string.prefs_database_section_restoring),
        icon = { Icon(painterResource(Res.drawable.baseline_cloud_download_24), null) }
    ) {
        val viewModel: DatabasePreferencesViewModel = koinViewModel()
        val restoreError by viewModel.dbRestoreError.collectAsState()

        val launcher = rememberFilePickerLauncher(
            type = FileKitType.File(extension = "sqlite"),
            mode = FileKitMode.Single
        ) { pickedFile ->
            if (pickedFile != null) {
                viewModel.restoreBackup(readSize = { pickedFile.size() }) { pickedFile.source() }
            }
        }

        when (restoreError.error) {
            DatabaseHelper.Error.NoError -> Unit
            DatabaseHelper.Error.EmptyFile ->
                EmptyFileDialogComponent { viewModel.onRestoreErrorDismissed() }

            else -> RestoreErrorDialogComponent(
                error = restoreError,
                onContactSupport = { viewModel.contactSupport() },
                onDismiss = { viewModel.onRestoreErrorDismissed() }
            )
        }
        RestoreComponent(
            onClick = { launcher.launch() }
        )
    }
    PrefsDivider()
}

@Composable
fun RestoreComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(Res.string.prefs_restore),
        description = stringResource(Res.string.prefs_restore_description),
        onClick = onClick
    )
}

@Composable
fun EmptyFileDialogComponent(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(Res.string.prefs_database_section_restoring)) },
        text = {
            Text(
                text = stringResource(
                    Res.string.prefs_restore_restore_error,
                    stringResource(Res.string.prefs_restore_restore_error_input_is_empty)
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.dialog_ok))
            }
        }
    )
}

@Composable
fun RestoreErrorDialogComponent(
    error: DatabasePreferencesViewModel.RestoreError,
    onContactSupport: () -> Unit,
    onDismiss: () -> Unit
) {
    val errorDetails = stringResource(
        when (error.error) {
            DatabaseHelper.Error.IncompatibleVersion -> Res.string.prefs_restore_restore_error_incompatible
            DatabaseHelper.Error.NotSqlite -> Res.string.prefs_restore_restore_error_not_sqlite
            DatabaseHelper.Error.RunMigration -> Res.string.prefs_restore_restore_error_run_migration
            DatabaseHelper.Error.DatabaseCreate -> Res.string.prefs_restore_restore_error_database_create
            DatabaseHelper.Error.DatabaseHelper -> Res.string.prefs_restore_restore_error_database_helper
            DatabaseHelper.Error.DatabaseQuery -> Res.string.prefs_restore_restore_error_database_query
            DatabaseHelper.Error.Corrupted -> Res.string.prefs_restore_restore_error_corrupted
            DatabaseHelper.Error.NoAccess -> Res.string.prefs_restore_restore_error_no_access
            DatabaseHelper.Error.InsufficientStorage -> Res.string.prefs_restore_restore_error_insufficient_storage
            DatabaseHelper.Error.DecryptionFailed -> Res.string.prefs_restore_restore_error_decryption_failed
            else -> Res.string.prefs_restore_restore_error_unknown
        },
        error.message
    ).trimEnd()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(Res.string.prefs_database_section_restoring)) },
        text = {
            Text(
                text = stringResource(
                    Res.string.prefs_restore_restore_error,
                    errorDetails
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.dialog_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onContactSupport) {
                Text(text = stringResource(Res.string.prefs_restore_contact_support))
            }
        }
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

@Preview
@Composable
private fun PreviewEmptyFileDialogComponent() {
    AppTheme {
        EmptyFileDialogComponent {}
    }
}
