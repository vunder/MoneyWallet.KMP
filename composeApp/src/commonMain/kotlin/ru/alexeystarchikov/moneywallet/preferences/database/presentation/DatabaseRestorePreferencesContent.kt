package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import kotlinx.io.Sink
import kotlinx.io.Source
import kotlinx.io.buffered
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_ok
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
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.application.getCrypto
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.Progress
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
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
        icon = { Icon(Icons.Default.CloudDownload, null) }
    ) {
        val viewModel: DatabasePreferencesViewModel = koinViewModel()
        var emptyFileError by remember { mutableStateOf(false) }
        var restoreError by remember { mutableStateOf(false) }
        val snackbarHostState = LocalSnackbarHostState.current
        val coroutineScope = rememberCoroutineScope()
        val appServices = koinInject<AppServices>()
        val fileManager = koinInject<FileManager>()

        var selectFile by remember { mutableStateOf(false) }
        if (selectFile) {
            appServices.SelectFile(
                media = "*/*",
                onSelect = { source ->
                    selectFile = false
                    source.buffered().use { rawSource ->
                        val header = rawSource.peek().use { x -> x.readByteArray(15) }
                        if (header.isNotEmpty()) {
                            val outputPath = fileManager.getDatabasePath("temp.sqlite")
                            SystemFileSystem.sink(outputPath).buffered().use { sink ->
                                decode(header, rawSource, sink)
                                sink.flush()
                            }
                        } else {
                            emptyFileError = true
                        }
                    }
                    if (!emptyFileError) {
                        viewModel.restoreDatabase("temp.sqlite") {
                            if (!it) {
                                // Removing temp file and all its leftovers
                                val file = fileManager.getDatabasePath("temp.sqlite")
                                val files = fileManager.listFiles(file.parent?.toString() ?: "")
                                    .filter { x -> x.startsWith("temp.sqlite") }
                                files.forEach { x ->
                                    SystemFileSystem.delete(fileManager.getDatabasePath(x))
                                }
                            }
                            restoreError = !it
                        }
                    }
                },
                onError = { e ->
                    selectFile = false
                    if (e::class.simpleName == "FileNotFoundException")
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                "Cannot open file",
                                duration = SnackbarDuration.Long
                            )
                        }
                    else
                        CrashesHelper.logError(
                            e,
                            "DatabaseRestorePreferences.restoreDatabaseFromIntent"
                        )
                }
            )
        }

        if (emptyFileError) {
            EmptyFileDialogComponent { emptyFileError = false }
        }
        if (restoreError) {
            val error by viewModel.dbRestoreError.collectAsState()

            RestoreErrorDialogComponent(error) { restoreError = false }
        }
        RestoreComponent(
            onClick = {
                selectFile = true
            }
        )
    }
    PrefsDivider()
}

private fun decode(header: ByteArray, inputStream: Source, outputStream: Sink) {
    val charArray = header.map { Char(it.toUShort()) }.toCharArray()
    val headerString = charArray.concatToString()
    if (headerString == "SQLite format 3") {
        //SQLite header - coping file "as is"
        inputStream.buffered().transferTo(outputStream)
        outputStream.flush()
    } else {
        //No SQLite header - decrypting
        getCrypto().decrypt(inputStream, outputStream)
    }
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
fun RestoreErrorDialogComponent(error: DatabaseHelper.Error, onDismiss: () -> Unit) {
    val errorDetails = stringResource(
        when (error) {
            DatabaseHelper.Error.IncompatibleVersion -> Res.string.prefs_restore_restore_error_incompatible
            DatabaseHelper.Error.NotSqlite -> Res.string.prefs_restore_restore_error_not_sqlite
            DatabaseHelper.Error.RunMigration -> Res.string.prefs_restore_restore_error_run_migration
            DatabaseHelper.Error.DatabaseCreate -> Res.string.prefs_restore_restore_error_database_create
            DatabaseHelper.Error.DatabaseHelper -> Res.string.prefs_restore_restore_error_database_helper
            DatabaseHelper.Error.DatabaseQuery -> Res.string.prefs_restore_restore_error_database_query
            else -> Res.string.prefs_restore_restore_error_unknown
        },
        error.name
    )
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
