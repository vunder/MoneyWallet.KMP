package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun DatabasePreferencesContent(
    onNavigateToImport: () -> Unit,
    onPurchaseDialog: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        DatabaseBackupPreferencesContent()

        DatabaseRestorePreferencesContent()

        DatabaseSavedBackupsPreferencesContent()

        DatabaseImportExportPreferencesContent(
            onNavigateToImport = onNavigateToImport,
            onCsvExportLimitations = { onPurchaseDialog("csv-export") },
            onExcelExportLimitations = { onPurchaseDialog("excel-export") }
        )

        DatabaseOtherPreferencesContent()
    }
}
