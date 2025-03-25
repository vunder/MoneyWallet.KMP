package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.io.asSink
import kotlinx.io.asSource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.application.CryptoImpl
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.preferences.database.application.DatabasePreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream

@Composable
fun DatabaseRestorePreferencesContent() {
    SettingsGroup(
        name = stringResource(id = R.string.prefs_database_section_restoring),
        icon = { Icon(Icons.Default.CloudDownload, null) }
    ) {
        val localContext = LocalContext.current
        val viewModel: DatabasePreferencesViewModel = koinViewModel()
        var emptyFileError by remember { mutableStateOf(false) }
        var restoreError by remember { mutableStateOf(false) }

        val backupContentObserver = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent(),
            onResult = { uri ->
                if (uri == null)
                    return@rememberLauncherForActivityResult

                try {
                    localContext.contentResolver.openInputStream(uri)?.let { openedStream ->
                        openedStream.use { inputStream ->
                            if (inputStream.available() <= 0) {
                                emptyFileError = true
                            } else {
                                val header = ByteArray(15)
                                val read = inputStream.read(header, 0, header.size)
                                if (read > 0) {
                                    FileOutputStream(localContext.getDatabasePath("temp.sqlite")).use { outputStream ->
                                        if (inputStream.markSupported()) {
                                            inputStream.reset()
                                            decode(header, inputStream, outputStream)
                                        } else {
                                            inputStream.close()
                                            localContext.contentResolver.openInputStream(uri)
                                                ?.let { newInputStream ->
                                                    decode(header, newInputStream, outputStream)
                                                }
                                        }
                                    }
                                    viewModel.restoreDatabase(localContext, "temp.sqlite") {
                                        restoreError = !it
                                    }
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    if (e is FileNotFoundException)
                        Toast.makeText(
                            localContext,
                            "Cannot open file from uri: $uri",
                            Toast.LENGTH_LONG
                        ).show()
                    else
                        CrashesHelper.logError(
                            e,
                            "DatabaseRestorePreferences.restoreDatabaseFromIntent"
                        )
                }
            }
        )

        if (emptyFileError) {
            EmptyFileDialogComponent { emptyFileError = false }
        }
        if (restoreError) {
            val error by viewModel.dbRestoreError.collectAsState()

            RestoreErrorDialogComponent(error) { restoreError = false }
        }
        RestoreComponent(
            onClick = {
                backupContentObserver.launch("*/*")
            }
        )
    }
    PrefsDivider()
}

private fun decode(header: ByteArray, inputStream: InputStream, outputStream: OutputStream) {
    if (String(header) != "SQLite format 3") {
        //No SQLite header - decrypting
        CryptoImpl().decrypt(inputStream.asSource(), outputStream.asSink(), null)
    } else {
        //SQLite header - coping file "as is"
        outputStream.write(header, 0, header.size)
        val buffer = ByteArray(4 * 1024) // or other buffer size
        var read: Int
        while (inputStream.read(buffer).also { read = it } != -1) {
            outputStream.write(buffer, 0, read)
        }
        outputStream.flush()
    }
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

@Composable
fun RestoreErrorDialogComponent(error: DatabaseHelper.Error, onDismiss: () -> Unit) {
    val errorDetails = stringResource(
        id = when (error) {
            DatabaseHelper.Error.IncompatibleVersion -> R.string.prefs_restore_restore_error_incompatible
            DatabaseHelper.Error.NotSqlite -> R.string.prefs_restore_restore_error_not_sqlite
            DatabaseHelper.Error.RunMigration -> R.string.prefs_restore_restore_error_run_migration
            DatabaseHelper.Error.DatabaseCreate -> R.string.prefs_restore_restore_error_database_create
            DatabaseHelper.Error.DatabaseHelper -> R.string.prefs_restore_restore_error_database_helper
            DatabaseHelper.Error.DatabaseQuery -> R.string.prefs_restore_restore_error_database_query
            else -> R.string.prefs_restore_restore_error_unknown
        },
        error.name
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.prefs_database_section_restoring)) },
        text = {
            Text(
                text = stringResource(
                    id = R.string.prefs_restore_restore_error,
                    errorDetails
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
