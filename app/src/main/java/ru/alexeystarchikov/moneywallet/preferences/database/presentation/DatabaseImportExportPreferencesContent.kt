package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.database.application.DatabasePreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.database.application.ExportToDataViewModel
import ru.alexeystarchikov.moneywallet.preferences.csvImport.CsvImportActivity
import ru.alexeystarchikov.moneywallet.preferences.database.domain.DataExportState
import ru.alexeystarchikov.moneywallet.preferences.database.domain.DataExportState.None.isNotInProgress
import ru.alexeystarchikov.moneywallet.preferences.database.domain.ExportType
import ru.alexeystarchikov.moneywallet.preferences.presentation.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DatabaseImportExportPreferencesContent() {
    val localContext = LocalContext.current
//    val coroutineScope = rememberCoroutineScope()
    val viewModel: DatabasePreferencesViewModel = hiltViewModel()
    val exportViewModel: ExportToDataViewModel = hiltViewModel()
    val exportState by exportViewModel.dataExportState.collectAsState()
    val snackbarHostState = LocalSnackbarHostState.current

    SettingsGroup(
        name = stringResource(id = R.string.prefs_database_import_export),
        icon = { Icon(painterResource(id = R.drawable.baseline_import_export_24), null) }
    ) {
        ImportFromCsvComponent(
            enabled = exportState.isNotInProgress(),
            available = viewModel.hasAccounts,
            onClick = {
                localContext.startActivity(Intent(localContext, CsvImportActivity::class.java))
            }
        )

        var showNonProVersionLimitations by remember { mutableStateOf(false) }
        var showNonProVersionLimitationsForCsv by remember { mutableStateOf(false) }
        if (showNonProVersionLimitations) {
            NonProVersionLimitationsDialog(
                csvExport = showNonProVersionLimitationsForCsv,
                onPurchase = {
                    showNonProVersionLimitations = false
                    ///TODO: Request purchase
                    Toast.makeText(
                        localContext,
                        "Please go to \"About\" page to purchase the app",
                        Toast.LENGTH_LONG
                    ).show()
                },
                onDismiss = { showNonProVersionLimitations = false }
            )
        }
        var showCsvExportDialog by remember { mutableStateOf(false) }
        if (showCsvExportDialog) {
            ExportToCsvDialog(
                viewModel = exportViewModel,
                onConfirm = {
                    showCsvExportDialog = false
                    exportViewModel.launchCsvExport(localContext)
                },
                onDismiss = { showCsvExportDialog = false }
            )
        }
        ExportToCsvComponent(
            enabled = exportState.isNotInProgress(),
            available = viewModel.hasAccounts,
            onClick = {
                if (viewModel.hasNoProLicense) {
                    showNonProVersionLimitationsForCsv = true
                    showNonProVersionLimitations = true
                } else
                    showCsvExportDialog = true
            }
        )

        var showExcelExportDialog by remember { mutableStateOf(false) }
        if (showExcelExportDialog) {
            ExportToExcelDialog(
                viewModel = exportViewModel,
                onConfirm = {
                    showExcelExportDialog = false
                    exportViewModel.launchExcelExport(localContext)
                },
                onDismiss = { showExcelExportDialog = false }
            )
        }
        ExportToExcelComponent(
            enabled = exportState.isNotInProgress(),
            available = viewModel.hasAccounts,
            onClick = {
                if (viewModel.hasNoProLicense) {
                    showNonProVersionLimitationsForCsv = false
                    showNonProVersionLimitations = true
                } else
                    showExcelExportDialog = true
            }
        )
    }
    PrefsDivider()

    when (exportState) {
        is DataExportState.ExportingAllAccounts -> {
            val state = exportState as DataExportState.ExportingAllAccounts
            val message = stringResource(
                id = when (state.exportType) {
                    ExportType.CsvExport -> R.string.prefs_database_export_csv_progress_all
                    ExportType.ExcelExport -> R.string.prefs_database_export_excel_progress_all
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
                id = when (state.exportType) {
                    ExportType.CsvExport -> R.string.prefs_database_export_csv_progress_single_account
                    ExportType.ExcelExport -> R.string.prefs_database_export_excel_progress_single_account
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
            val state = exportState as DataExportState.ExportCompleted
            val uri =
                FileProvider.getUriForFile(
                    localContext,
                    "${BuildConfig.APPLICATION_ID}.provider",
                    state.file
                )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = when (state.exportType) {
                    ExportType.CsvExport -> "text/csv"
                    ExportType.ExcelExport -> "application/vnd.ms-excel"
                }
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra(
                    Intent.EXTRA_STREAM,
                    uri
                )
            }
            val chooser = Intent.createChooser(
                shareIntent,
                stringResource(id = R.string.prefs_database_export_csv_select_target_title)
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val resInfoList = localContext.packageManager
                .queryIntentActivities(chooser, PackageManager.MATCH_DEFAULT_ONLY)
            for (resolveInfo in resInfoList) {
                val packageName = resolveInfo.activityInfo.packageName
                localContext.grantUriPermission(
                    packageName,
                    uri,
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            localContext.startActivity(chooser)
            exportViewModel.finishExport()
        }

        is DataExportState.ExportError -> {
            snackbarHostState.currentSnackbarData?.dismiss()
            val state = exportState as DataExportState.ExportError
            val message = stringResource(
                id = when (state.exportType) {
                    ExportType.CsvExport -> R.string.prefs_database_export_csv_error
                    ExportType.ExcelExport -> R.string.prefs_database_export_excel_error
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
        name = stringResource(id = R.string.prefs_database_import_from_csv_title),
        description = stringResource(id = if (!available) R.string.prefs_database_export_not_available_without_accounts else R.string.prefs_database_import_from_csv_summary),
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
        name = stringResource(id = R.string.prefs_database_export_csv_title),
        description = stringResource(id = if (!available) R.string.prefs_database_export_not_available_without_accounts else R.string.prefs_database_export_csv_summary),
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
        name = stringResource(id = R.string.prefs_database_export_excel_title),
        description = stringResource(id = if (!available) R.string.prefs_database_export_not_available_without_accounts else R.string.prefs_database_export_excel_summary),
        enabled = enabled && available,
        onClick = onClick
    )
}

@Composable
fun NonProVersionLimitationsDialog(
    csvExport: Boolean,
    onPurchase: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        title = { Text(text = stringResource(id = if (csvExport) R.string.prefs_database_export_csv_title else R.string.prefs_database_export_excel_title)) },
        text = { Text(text = stringResource(id = if (csvExport) R.string.prefs_database_export_csv_not_available else R.string.prefs_database_export_excel_not_available)) },
        onDismissRequest = onDismiss,
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.dialog_cancel))
            }
        },
        confirmButton = {
            TextButton(onClick = onPurchase) {
                Text(text = stringResource(id = R.string.prefs_purchase))
            }
        }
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

@Preview
@Composable
fun PreviewCsvNonProVersionLimitationsDialog() {
    AppTheme {
        NonProVersionLimitationsDialog(
            csvExport = true,
            onPurchase = {},
            onDismiss = {}
        )
    }
}

@Preview
@Composable
fun PreviewExcelNonProVersionLimitationsDialog() {
    AppTheme {
        NonProVersionLimitationsDialog(
            csvExport = false,
            onPurchase = {},
            onDismiss = {}
        )
    }
}
