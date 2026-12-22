package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.openFileSaver
import io.github.vinceglb.filekit.write
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.io.files.SystemFileSystem
import me.kosert.flowbus.GlobalBus
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_import_export_24
import moneywallet.composeapp.generated.resources.prefs_database_export_csv_error
import moneywallet.composeapp.generated.resources.prefs_database_export_csv_progress_all
import moneywallet.composeapp.generated.resources.prefs_database_export_csv_progress_single_account
import moneywallet.composeapp.generated.resources.prefs_database_export_csv_summary
import moneywallet.composeapp.generated.resources.prefs_database_export_csv_title
import moneywallet.composeapp.generated.resources.prefs_database_export_excel_error
import moneywallet.composeapp.generated.resources.prefs_database_export_excel_progress_all
import moneywallet.composeapp.generated.resources.prefs_database_export_excel_progress_single_account
import moneywallet.composeapp.generated.resources.prefs_database_export_excel_summary
import moneywallet.composeapp.generated.resources.prefs_database_export_excel_title
import moneywallet.composeapp.generated.resources.prefs_database_export_not_available_without_accounts
import moneywallet.composeapp.generated.resources.prefs_database_import_export
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_summary
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.domain.ToastMessageEvent
import ru.alexeystarchikov.moneywallet.helpers.nameWithoutExtension
import ru.alexeystarchikov.moneywallet.preferences.database.application.DatabasePreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.database.application.ExportToDataViewModel
import ru.alexeystarchikov.moneywallet.preferences.database.domain.DataExportState
import ru.alexeystarchikov.moneywallet.preferences.database.domain.DataExportState.None.isNotInProgress
import ru.alexeystarchikov.moneywallet.preferences.database.domain.ExportType
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DatabaseImportExportPreferencesContent(
    onNavigateToImport: () -> Unit
) {
    val viewModel: DatabasePreferencesViewModel = koinViewModel()
    val hasAccounts by viewModel.hasAccountsFlow.collectAsState(false)
    val exportViewModel: ExportToDataViewModel = koinViewModel()
    val exportState by exportViewModel.dataExportState.collectAsState()
    val snackbarHostState = LocalSnackbarHostState.current

    SettingsGroup(
        name = stringResource(Res.string.prefs_database_import_export),
        icon = { Icon(painterResource(Res.drawable.baseline_import_export_24), null) }
    ) {
        ImportFromCsvComponent(
            enabled = exportState.isNotInProgress(),
            available = hasAccounts,
            onClick = onNavigateToImport
        )

        var showCsvExportDialog by remember { mutableStateOf(false) }
        if (showCsvExportDialog) {
            ExportToCsvDialog(
                viewModel = exportViewModel,
                onConfirm = {
                    showCsvExportDialog = false
                    exportViewModel.launchCsvExport()
                },
                onDismiss = { showCsvExportDialog = false }
            )
        }
        ExportToCsvComponent(
            enabled = exportState.isNotInProgress(),
            available = hasAccounts,
            onClick = { showCsvExportDialog = true }
        )

        var showExcelExportDialog by remember { mutableStateOf(false) }
        if (showExcelExportDialog) {
            ExportToExcelDialog(
                viewModel = exportViewModel,
                onConfirm = {
                    showExcelExportDialog = false
                    exportViewModel.launchExcelExport()
                },
                onDismiss = { showExcelExportDialog = false }
            )
        }
        ExportToExcelComponent(
            enabled = exportState.isNotInProgress(),
            available = hasAccounts,
            onClick = { showExcelExportDialog = true }
        )
    }
    PrefsDivider()

    when (exportState) {
        is DataExportState.ExportingAllAccounts -> {
            val state = exportState as DataExportState.ExportingAllAccounts
            val message = stringResource(
                when (state.exportType) {
                    ExportType.CsvExport -> Res.string.prefs_database_export_csv_progress_all
                    ExportType.ExcelExport -> Res.string.prefs_database_export_excel_progress_all
                }
            )
            LaunchedEffect(true) {
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    withDismissAction = true,
                    duration = SnackbarDuration.Indefinite
                )
                if (result == SnackbarResult.Dismissed)
                    state.cancel()
            }
        }

        is DataExportState.ExportingSingleAccount -> {
            val state = exportState as DataExportState.ExportingSingleAccount
            val message = stringResource(
                when (state.exportType) {
                    ExportType.CsvExport -> Res.string.prefs_database_export_csv_progress_single_account
                    ExportType.ExcelExport -> Res.string.prefs_database_export_excel_progress_single_account
                },
                state.accountName
            )
            LaunchedEffect(true) {
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    withDismissAction = true,
                    duration = SnackbarDuration.Indefinite
                )
                if (result == SnackbarResult.Dismissed)
                    state.cancel()
            }
        }

        is DataExportState.ExportCompleted -> {
            snackbarHostState.currentSnackbarData?.dismiss()
            val crashLogger = koinInject<CrashLogger>()
            val state = exportState as DataExportState.ExportCompleted
            val type = when (state.exportType) {
                ExportType.CsvExport -> "csv"
                ExportType.ExcelExport -> "xlsx"
            }

            CoroutineScope(Dispatchers.IO).launch {
                val file = FileKit.openFileSaver(
                    suggestedName = state.file.nameWithoutExtension,
                    defaultExtension = type,
                    dialogSettings = FileKitDialogSettings.createDefault()
                )
                try {
                    file?.write(PlatformFile(state.file))
                    SystemFileSystem.delete(state.file)
                } catch (ex: Throwable) {
                    GlobalBus.post(
                        ToastMessageEvent(
                            "Error saving file\n" + (ex.message ?: ""),
                            ToastMessageEvent.ToastDurationType.SHORT
                        )
                    )
                    crashLogger.logError(
                        ex,
                        "DatabaseImportExportPreferencesContent.DataExportState.ExportCompleted"
                    )
                }
            }

            exportViewModel.finishExport()
        }

        is DataExportState.ExportError -> {
            snackbarHostState.currentSnackbarData?.dismiss()
            val state = exportState as DataExportState.ExportError
            val message = stringResource(
                when (state.exportType) {
                    ExportType.CsvExport -> Res.string.prefs_database_export_csv_error
                    ExportType.ExcelExport -> Res.string.prefs_database_export_excel_error
                },
                state.exportType
            )
            LaunchedEffect(true) {
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Short
                )
            }
        }

        else -> {}//snackbarHostState.currentSnackbarData?.dismiss()
    }
}

@Composable
fun ImportFromCsvComponent(
    enabled: Boolean,
    available: Boolean,
    onClick: () -> Unit
) {
    SettingsClickable(
        name = stringResource(Res.string.prefs_database_import_from_csv_title),
        description = stringResource(
            if (!available)
                Res.string.prefs_database_export_not_available_without_accounts
            else
                Res.string.prefs_database_import_from_csv_summary
        ),
        enabled = enabled && available,
        onClick = onClick
    )
}

@Composable
fun ExportToCsvComponent(
    enabled: Boolean,
    available: Boolean,
    onClick: () -> Unit
) {
    SettingsClickable(
        name = stringResource(Res.string.prefs_database_export_csv_title),
        description = stringResource(
            if (!available)
                Res.string.prefs_database_export_not_available_without_accounts
            else
                Res.string.prefs_database_export_csv_summary
        ),
        enabled = enabled && available,
        onClick = onClick
    )
}

@Composable
fun ExportToExcelComponent(
    enabled: Boolean,
    available: Boolean,
    onClick: () -> Unit
) {
    SettingsClickable(
        name = stringResource(Res.string.prefs_database_export_excel_title),
        description = stringResource(
            if (!available)
                Res.string.prefs_database_export_not_available_without_accounts
            else
                Res.string.prefs_database_export_excel_summary
        ),
        enabled = enabled && available,
        onClick = onClick
    )
}

@Preview
@Composable
private fun PreviewImportFromCsvComponent() {
    AppTheme {
        ImportFromCsvComponent(enabled = true, available = true, onClick = {})
    }
}

@Preview
@Composable
private fun PreviewDisabledImportFromCsvComponent() {
    AppTheme {
        ImportFromCsvComponent(enabled = false, available = true, onClick = {})
    }
}

@Preview
@Composable
private fun PreviewUnavailableImportFromCsvComponent() {
    AppTheme {
        ImportFromCsvComponent(enabled = true, available = false, onClick = {})
    }
}

@Preview
@Composable
private fun PreviewExportToCsvComponent() {
    AppTheme {
        ExportToCsvComponent(enabled = true, available = true, onClick = {})
    }
}

@Preview
@Composable
private fun PreviewExportToExcelComponent() {
    AppTheme {
        ExportToExcelComponent(enabled = true, available = true, onClick = {})
    }
}
