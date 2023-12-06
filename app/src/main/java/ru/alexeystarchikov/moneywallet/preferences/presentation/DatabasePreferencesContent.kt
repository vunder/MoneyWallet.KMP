package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider

@Composable
fun DatabasePreferencesContent() {
    Column(modifier = Modifier.fillMaxWidth()) {
        DatabaseBackupPreferencesContent()

        PrefsDivider()

        DatabaseRestorePreferencesContent()

        PrefsDivider()

        DatabaseImportPreferencesContent()

        PrefsDivider()

        DatabaseOtherPreferencesContent()
    }
}
