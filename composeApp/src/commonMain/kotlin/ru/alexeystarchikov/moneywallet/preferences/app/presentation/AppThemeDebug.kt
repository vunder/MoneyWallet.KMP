package ru.alexeystarchikov.moneywallet.preferences.app.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun AppThemeDebug(
    settingsTheme: String,
    systemTheme: String,
) {
    Column {
        ListItem(
            headlineContent = { Text("Settings theme") },
            supportingContent = { Text(settingsTheme) }
        )
        ListItem(
            headlineContent = { Text("System theme") },
            supportingContent = { Text(systemTheme) }
        )
    }
}

@Preview
@Composable
private fun PreviewAppThemeDebug() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AppThemeDebug(
            settingsTheme = "light",
            systemTheme = "dark"
        )
    }
}
