package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun DatabasePreferencesContent(
    modifier: Modifier = Modifier,
    onNavigateToImport: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
    ) {
        DatabaseBackupPreferencesContent()

        DatabaseRestorePreferencesContent()

        DatabaseImportExportPreferencesContent(
            onNavigateToImport = onNavigateToImport
        )

        DatabaseOtherPreferencesContent()
    }
}
