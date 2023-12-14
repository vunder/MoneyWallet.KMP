package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.preferences.presentation.database_preferences.DatabaseBackupPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.presentation.database_preferences.DatabaseImportExportPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.presentation.database_preferences.DatabaseOtherPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.presentation.database_preferences.DatabaseRestorePreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.presentation.database_preferences.DatabaseSavedBackupsPreferencesContent

@Composable
fun DatabasePreferencesContent(snackbarHostState: SnackbarHostState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        DatabaseBackupPreferencesContent()

        DatabaseRestorePreferencesContent()

        DatabaseSavedBackupsPreferencesContent()

        DatabaseImportExportPreferencesContent(snackbarHostState)

        DatabaseOtherPreferencesContent()
    }
}
