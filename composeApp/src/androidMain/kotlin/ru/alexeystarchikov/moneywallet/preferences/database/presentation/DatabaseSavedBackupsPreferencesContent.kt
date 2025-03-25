package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import android.util.Log
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.io.asSink
import kotlinx.io.asSource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.application.CryptoImpl
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.preferences.database.application.DatabasePreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.database.domain.SavedBackupModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetDivider
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetItem
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetSystemSpacer
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.io.File
import java.io.FileInputStream

@Composable
fun DatabaseSavedBackupsPreferencesContent() {
    val viewModel: DatabasePreferencesViewModel = koinViewModel()
    val localContext = LocalContext.current
    LaunchedEffect(true) {
        viewModel.refreshSavedBackups(localContext)
    }
    val savedBackups by viewModel.savedBackups.collectAsState()

    if (savedBackups.isNotEmpty()) {
        var showBottomSheet by remember { mutableStateOf(false) }
        var selectedFile by remember { mutableStateOf(SavedBackupModel("", "", 0)) }
        var showDeleteFileDialog by remember { mutableStateOf(false) }

        if (showBottomSheet) {
            val activity = LocalActivity.current!!

            FileBottomSheetDialog(
                filename = selectedFile.filename,
                onBackup = {
                    val savedFile = File(selectedFile.fullpath)
                    val outputFile = File(activity.cacheDir, selectedFile.filename)
                    // Encrypting data
                    val encrypted = try {
                        Log.d("db prefs", "save backup: encrypt start")
                        FileInputStream(savedFile).use { inputStream ->
                            outputFile.outputStream().use { outputStream ->
                                CryptoImpl().encrypt(
                                    inputStream.asSource(),
                                    outputStream.asSink()
                                )
                                Log.d("db prefs", "save backup: encrypt finish")
                            }
                        }
                        savedFile.delete()
                        true
                    } catch (e: Exception) {
                        if (outputFile.exists())
                            outputFile.delete()
                        CrashesHelper.logError(e, "DatabaseSavedBackupsPreferencesContent.encrypt")
                        false
                    }

                    if (encrypted)
                        CoroutineScope(Dispatchers.IO).launch {
                            if (viewModel.initCloudStorage(activity)) {
                                viewModel.launchSavedBackupUpload(localContext, outputFile.path)
                            }
                            showBottomSheet = false
                            viewModel.refreshSavedBackups(localContext)
                        }
                },
                onUpload = {
                    CoroutineScope(Dispatchers.IO).launch {
                        if (viewModel.initCloudStorage(activity)) {
                            val newFile = File(activity.cacheDir, selectedFile.filename)
                            File(selectedFile.fullpath).apply {
                                copyTo(newFile, true)
                                delete()
                            }
                            viewModel.launchSavedBackupUpload(localContext, newFile.path)
                        }
                        showBottomSheet = false
                        viewModel.refreshSavedBackups(localContext)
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
                    File(selectedFile.fullpath).delete()
                    viewModel.refreshSavedBackups(localContext)
                },
                onDismiss = { showDeleteFileDialog = false }
            )
        }

        SettingsGroup(
            name = stringResource(id = R.string.prefs_database_saved_backups),
            description = stringResource(
                id = R.string.prefs_database_saved_backups_description,
                savedBackups.size
            ),
            icon = { Icon(Icons.Default.FileCopy, null) }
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
        description = stringResource(id = R.string.prefs_database_saved_backups_file, size),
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
    val modalBottomSheetState = rememberModalBottomSheetState()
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
            icon = Icons.Default.CloudUpload,
            text = stringResource(id = R.string.prefs_backup),
            description = stringResource(id = R.string.prefs_database_saved_backups_file_backup_description)
        )

        BottomSheetItem(
            onClick = {
                scope.launch {
                    modalBottomSheetState.hide()
                    onDismiss()
                    onUpload()
                }
            },
            icon = Icons.Default.CloudDownload,
            text = stringResource(id = R.string.prefs_database_saved_backups_file_upload),
            description = stringResource(id = R.string.prefs_database_saved_backups_file_upload_description)
        )

        BottomSheetItem(
            onClick = {
                scope.launch {
                    modalBottomSheetState.hide()
                    onDismiss()
                    onDelete()
                }
            },
            icon = Icons.Default.Delete,
            text = stringResource(id = R.string.budget_delete)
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
        title = { Text(text = stringResource(id = R.string.prefs_database_saved_backups_file_delete_title)) },
        text = {
            Text(
                text = stringResource(
                    id = R.string.prefs_database_saved_backups_file_delete_message,
                    filename
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = stringResource(id = R.string.prefs_database_saved_backups_file_delete_yes))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.dialog_no))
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
