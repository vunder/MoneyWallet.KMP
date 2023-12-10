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
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.csvImport.CsvImportActivity
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.time.LocalDate

@Composable
fun DatabaseImportExportPreferencesContent() {
    val localContext = LocalContext.current

    SettingsGroup(
        name = stringResource(id = R.string.prefs_database_import_export),
        icon = { Icon(painterResource(id = R.drawable.baseline_import_export_24), null) }
    ) {
        ImportFromCsvComponent {
            localContext.startActivity(Intent(localContext, CsvImportActivity::class.java))
        }

        var showCsvExportDialog by remember { mutableStateOf(false) }
        if (showCsvExportDialog) {
            ExportToCsvDialog(
                startDate = LocalDate.now(),
                endDate = LocalDate.now(),
                onDismiss = { showCsvExportDialog = false }
            )
        }
        ExportToCsvComponent { showCsvExportDialog = true }

        ExportToExcelComponent {}
    }
    PrefsDivider()
}

@Composable
fun ImportFromCsvComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_database_import_from_csv_title),
        description = stringResource(id = R.string.prefs_database_import_from_csv_summary),
        onClick = onClick
    )
}

@Composable
fun ExportToCsvComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_database_export_csv_title),
        description = stringResource(id = R.string.prefs_database_export_csv_summary),
        onClick = onClick
    )
}

@Composable
fun ExportToExcelComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_database_export_excel_title),
        description = stringResource(id = R.string.prefs_database_export_excel_summary),
        onClick = onClick
    )
}

@Preview
@Composable
private fun PreviewImportFromCsvComponent() {
    AppTheme {
        ImportFromCsvComponent(onClick = {})
    }
}

@Preview
@Composable
private fun PreviewExportToCsvComponent() {
    AppTheme {
        ExportToCsvComponent(onClick = {})
    }
}

@Preview
@Composable
private fun PreviewExportToExcelComponent() {
    AppTheme {
        ExportToExcelComponent(onClick = {})
    }
}
