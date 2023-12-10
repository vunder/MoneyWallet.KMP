package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DatabaseImportExportPreferencesContent() {
    SettingsGroup(
        name = stringResource(id = R.string.prefs_database_import_export),
        icon = { Icon(painterResource(id = R.drawable.baseline_import_export_24), null) }
    ) {
        ImportFromCsvComponent()
        ExportToCsvComponent()
        ExportToExcelComponent()
    }
    PrefsDivider()
}

@Composable
fun ImportFromCsvComponent() {

}

@Composable
fun ExportToCsvComponent() {

}

@Composable
fun ExportToExcelComponent() {

}

@Preview
@Composable
private fun PreviewImportFromCsvComponent() {
    AppTheme {
        ImportFromCsvComponent()
    }
}

@Preview
@Composable
private fun PreviewExportToCsvComponent() {
    AppTheme {
        ExportToCsvComponent()
    }
}

@Preview
@Composable
private fun PreviewExportToExcelComponent() {
    AppTheme {
        ExportToExcelComponent()
    }
}
