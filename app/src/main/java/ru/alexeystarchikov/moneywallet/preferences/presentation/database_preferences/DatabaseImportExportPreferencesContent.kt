package ru.alexeystarchikov.moneywallet.preferences.presentation.database_preferences

import android.content.Intent
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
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
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.application.DatabasePreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.application.ExportToCsvViewModel
import ru.alexeystarchikov.moneywallet.preferences.csvImport.CsvImportActivity
import ru.alexeystarchikov.moneywallet.preferences.domain.DataExportState
import ru.alexeystarchikov.moneywallet.preferences.domain.DataExportState.ExportingAllAccountToCsv.isNotInProgress
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DatabaseImportExportPreferencesContent(snackbarHostState: SnackbarHostState) {
    val localContext = LocalContext.current
//    val coroutineScope = rememberCoroutineScope()
    val viewModel: DatabasePreferencesViewModel = hiltViewModel()
    val csvExportViewModel: ExportToCsvViewModel = hiltViewModel()
    val exportState by csvExportViewModel.dataExportState.collectAsState()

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
                viewModel = csvExportViewModel,
                onConfirm = {
                    showCsvExportDialog = false
                    CoroutineScope(Dispatchers.IO).launch {
                        csvExportViewModel.launchCsvExport()
                    }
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
                }
                showCsvExportDialog = true
            }
        )

        ExportToExcelComponent(
            enabled = exportState.isNotInProgress(),
            available = viewModel.hasAccounts,
            onClick = {
                if (viewModel.hasNoProLicense) {
                    showNonProVersionLimitationsForCsv = false
                    showNonProVersionLimitations = true
                }
            }
        )
    }
    PrefsDivider()

    when (exportState) {
        DataExportState.ExportingAllAccountToCsv -> {
            val message = stringResource(id = R.string.prefs_database_export_csv_progress_all)
            LaunchedEffect(true) {
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    withDismissAction = true,
                    duration = SnackbarDuration.Indefinite
                )
                if (result == SnackbarResult.Dismissed)
                    csvExportViewModel.cancelExport()
            }
        }

        is DataExportState.ExportingSingleAccountToCsv -> {
            val accountName =
                (exportState as DataExportState.ExportingSingleAccountToCsv).accountName
            val message = stringResource(
                id = R.string.prefs_database_export_csv_progress_single_account,
                accountName
            )
            LaunchedEffect(true) {
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    withDismissAction = true,
                    duration = SnackbarDuration.Indefinite
                )
                if (result == SnackbarResult.Dismissed)
                    csvExportViewModel.cancelExport()
            }
        }

        DataExportState.ExportCompleted -> snackbarHostState.currentSnackbarData?.dismiss()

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
