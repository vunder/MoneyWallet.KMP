package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_cloud_download_24
import moneywallet.composeapp.generated.resources.baseline_cloud_upload_24
import moneywallet.composeapp.generated.resources.baseline_delete_24
import moneywallet.composeapp.generated.resources.baseline_file_copy_24
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.dialog_no
import moneywallet.composeapp.generated.resources.prefs_backup
import moneywallet.composeapp.generated.resources.prefs_database_saved_backups
import moneywallet.composeapp.generated.resources.prefs_database_saved_backups_description
import moneywallet.composeapp.generated.resources.prefs_database_saved_backups_file
import moneywallet.composeapp.generated.resources.prefs_database_saved_backups_file_backup_description
import moneywallet.composeapp.generated.resources.prefs_database_saved_backups_file_delete_message
import moneywallet.composeapp.generated.resources.prefs_database_saved_backups_file_delete_title
import moneywallet.composeapp.generated.resources.prefs_database_saved_backups_file_delete_yes
import moneywallet.composeapp.generated.resources.prefs_database_saved_backups_file_upload
import moneywallet.composeapp.generated.resources.prefs_database_saved_backups_file_upload_description
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.application.getCrypto
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.preferences.database.application.DatabasePreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.database.domain.SavedBackupModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetDivider
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetItem
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetSystemSpacer
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DatabaseSavedBackupsPreferencesContent() {
    val viewModel: DatabasePreferencesViewModel = koinViewModel()
    LaunchedEffect(true) {
        viewModel.refreshSavedBackups()
    }
    val savedBackups by viewModel.savedBackups.collectAsState()

    if (savedBackups.isNotEmpty()) {
        var showBottomSheet by remember { mutableStateOf(false) }
        var selectedFile by remember { mutableStateOf(SavedBackupModel("", "", 0)) }
        var showDeleteFileDialog by remember { mutableStateOf(false) }

        if (showBottomSheet) {
            val fileManager = koinInject<FileManager>()
            val crashLogger: CrashLogger = koinInject()

            FileBottomSheetDialog(
                filename = selectedFile.filename,
                onBackup = {
                    val savedPath = Path(selectedFile.fullpath)
                    val outputPath = fileManager.getCachePath(selectedFile.filename)
                    // Encrypting data
                    val encrypted = try {
                        Log.d("db prefs", "save backup: encrypt start")
                        SystemFileSystem.source(savedPath).use { source ->
                            SystemFileSystem.sink(outputPath).use { sink ->
                                getCrypto().encrypt(source.buffered(), sink.buffered())
                                Log.d("db prefs", "save backup: encrypt finish")
                            }
                        }
                        SystemFileSystem.delete(savedPath)
                        true
                    } catch (e: Exception) {
                        if (SystemFileSystem.exists(outputPath))
                            SystemFileSystem.delete(outputPath)
                        crashLogger.logError(e, "DatabaseSavedBackupsPreferencesContent.encrypt")
                        false
                    }

                    if (encrypted) {
                        CoroutineScope(Dispatchers.IO).launch {
                            if (viewModel.initCloudStorage()) {
                                viewModel.launchSavedBackupUpload(outputPath.toString())
                            }
                            showBottomSheet = false
                            viewModel.refreshSavedBackups()
                        }
                    }
                },
                onUpload = {
                    CoroutineScope(Dispatchers.IO).launch {
                        if (viewModel.initCloudStorage()) {
                            val newFile = fileManager.getCachePath(selectedFile.filename)
                            SystemFileSystem.source(Path(selectedFile.fullpath)).use { source ->
                                SystemFileSystem.sink(newFile).use { sink ->
                                    source.buffered().transferTo(sink)
                                }
                            }
                            viewModel.launchSavedBackupUpload(newFile.toString())
                        }
                        showBottomSheet = false
                        viewModel.refreshSavedBackups()
                    }
                },
                onDelete = {
                    showBottomSheet = false
                    showDeleteFileDialog = true
                },
                onDismiss = { showBottomSheet = false }
            )
        }
        if (showDeleteFileDialog) {
            DeleteFileDialog(
                filename = selectedFile.filename,
                onConfirm = {
                    showDeleteFileDialog = false
                    SystemFileSystem.delete(Path(selectedFile.fullpath))
                    viewModel.refreshSavedBackups()
                },
                onDismiss = { showDeleteFileDialog = false }
            )
        }

        SettingsGroup(
            name = stringResource(Res.string.prefs_database_saved_backups),
            description = stringResource(
                Res.string.prefs_database_saved_backups_description,
                savedBackups.size.toString()
            ),
            icon = { Icon(painterResource(Res.drawable.baseline_file_copy_24), null) }
        ) {
            savedBackups.forEach {
                SavedBackupComponent(
                    name = it.filename,
                    size = it.length / 1024f,
                    onClick = {
                        selectedFile = it
                        showBottomSheet = true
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
        description = stringResource(
            Res.string.prefs_database_saved_backups_file,
            currentPlatform.formatNumber(size, 2)
        ),
        onClick = onClick
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileBottomSheetDialog(
    filename: String,
    onBackup: () -> Unit,
    onUpload: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val modalBottomSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = modalBottomSheetState,
        dragHandle = { }
    ) {
        Text(
            modifier = Modifier
                .padding(10.dp)
                .padding(start = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            text = filename
        )

        BottomSheetDivider()

        BottomSheetItem(
            onClick = {
                scope.launch {
                    modalBottomSheetState.hide()
                    onDismiss()
                    onBackup()
                }
            },
            icon = Res.drawable.baseline_cloud_upload_24,
            text = stringResource(Res.string.prefs_backup),
            description = stringResource(Res.string.prefs_database_saved_backups_file_backup_description)
        )

        BottomSheetItem(
            onClick = {
                scope.launch {
                    modalBottomSheetState.hide()
                    onDismiss()
                    onUpload()
                }
            },
            icon = Res.drawable.baseline_cloud_download_24,
            text = stringResource(Res.string.prefs_database_saved_backups_file_upload),
            description = stringResource(Res.string.prefs_database_saved_backups_file_upload_description)
        )

        BottomSheetItem(
            onClick = {
                scope.launch {
                    modalBottomSheetState.hide()
                    onDismiss()
                    onDelete()
                }
            },
            icon = Res.drawable.baseline_delete_24,
            text = stringResource(Res.string.budget_delete)
        )

        BottomSheetSystemSpacer()
    }
}

@Composable
fun DeleteFileDialog(
    filename: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(Res.string.prefs_database_saved_backups_file_delete_title)) },
        text = {
            Text(
                text = stringResource(
                    Res.string.prefs_database_saved_backups_file_delete_message,
                    filename
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = stringResource(Res.string.prefs_database_saved_backups_file_delete_yes))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.dialog_no))
            }
        }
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

@Preview
@Composable
private fun PreviewFileBottomSheetDialog() {
    AppTheme {
        FileBottomSheetDialog(
            filename = "saved file.bak",
            onBackup = {},
            onUpload = {},
            onDelete = {},
            onDismiss = {}
        )
    }
}

@Preview
@Composable
private fun PreviewDeleteFileDialog() {
    AppTheme {
        DeleteFileDialog(
            filename = "File-to-delete.bak",
            onConfirm = {},
            onDismiss = {}
        )
    }
}
