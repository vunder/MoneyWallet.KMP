package ru.alexeystarchikov.moneywallet.preferences.presentation.database_preferences

import android.content.Intent
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.application.DatabasePreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.csvImport.CsvImportActivity
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DatabaseImportExportPreferencesContent() {
    val localContext = LocalContext.current
    val viewModel: DatabasePreferencesViewModel = hiltViewModel()

    SettingsGroup(
        name = stringResource(id = R.string.prefs_database_import_export),
        icon = { Icon(painterResource(id = R.drawable.baseline_import_export_24), null) }
    ) {
        ImportFromCsvComponent(viewModel.noAccounts) {
            localContext.startActivity(Intent(localContext, CsvImportActivity::class.java))
        }

        var showCsvExportDialog by remember { mutableStateOf(false) }
        if (showCsvExportDialog) {
            ExportToCsvDialog(
                onDismiss = { showCsvExportDialog = false }
            )
        }
        ExportToCsvComponent(viewModel.noAccounts) { showCsvExportDialog = true }

        ExportToExcelComponent(viewModel.noAccounts) {}
    }
    PrefsDivider()
}

@Composable
fun ImportFromCsvComponent(disabled: Boolean, onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_database_import_from_csv_title),
        description = stringResource(id = if (disabled) R.string.prefs_database_export_not_available_without_accounts else R.string.prefs_database_import_from_csv_summary),
        enabled = !disabled,
        onClick = onClick
    )
}

@Composable
fun ExportToCsvComponent(disabled: Boolean, onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_database_export_csv_title),
        description = stringResource(id = if (disabled) R.string.prefs_database_export_not_available_without_accounts else R.string.prefs_database_export_csv_summary),
        enabled = !disabled,
        onClick = onClick
    )
}

@Composable
fun ExportToExcelComponent(disabled: Boolean, onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_database_export_excel_title),
        description = stringResource(id = if (disabled) R.string.prefs_database_export_not_available_without_accounts else R.string.prefs_database_export_excel_summary),
        enabled = !disabled,
        onClick = onClick
    )
}

@Preview
@Composable
private fun PreviewImportFromCsvComponent() {
    AppTheme {
        ImportFromCsvComponent(disabled = false, onClick = {})
    }
}

@Preview
@Composable
private fun PreviewDisabledImportFromCsvComponent() {
    AppTheme {
        ImportFromCsvComponent(disabled = true, onClick = {})
    }
}

@Preview
@Composable
private fun PreviewExportToCsvComponent() {
    AppTheme {
        ExportToCsvComponent(disabled = false, onClick = {})
    }
}

@Preview
@Composable
private fun PreviewExportToExcelComponent() {
    AppTheme {
        ExportToExcelComponent(disabled = false, onClick = {})
    }
}
