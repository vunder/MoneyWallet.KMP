package ru.alexeystarchikov.moneywallet.preferences.presentation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.PointerIcon.Companion.Text
import androidx.compose.ui.platform.LocalContext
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
        val localContext = LocalContext.current
        var emptyFileError by remember { mutableStateOf(false) }

        val backupContentObserver = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent(),
            onResult = {
                if (it == null)
                    return@rememberLauncherForActivityResult

                localContext.contentResolver.openInputStream(it)?.let { openedStream ->
                    openedStream.use { inputStream ->
                        if (inputStream.available() <= 0) {
                            emptyFileError = true
                        } else {

                        }
                    }
                }
            }
        )

        if (emptyFileError) {
            EmptyFileDialogComponent { emptyFileError = false }
        }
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

@Composable
fun EmptyFileDialogComponent(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.prefs_database_section_restoring)) },
        text = {
            Text(
                text = stringResource(
                    id = R.string.prefs_restore_restore_error,
                    stringResource(id = R.string.prefs_restore_restore_error_input_is_empty)
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.dialog_ok))
            }
        }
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

@Preview
@Composable
private fun PreviewEmptyFileDialogComponent() {
    AppTheme {
        EmptyFileDialogComponent {}
    }
}