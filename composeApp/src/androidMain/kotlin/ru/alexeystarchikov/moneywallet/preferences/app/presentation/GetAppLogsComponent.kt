package ru.alexeystarchikov.moneywallet.preferences.app.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun GetAppLogsComponent(
    visibility: State<Boolean>,
    onClick: () -> Unit
) {
    if (visibility.value)
        SettingsClickable(
            icon = { Icon(Icons.Default.DataObject, null) },
            name = "Get app logs",
            onClick = onClick
        )
}

@PreviewLightDark
@Composable
private fun PreviewGetAppLogsComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        GetAppLogsComponent(
            visibility = remember { mutableStateOf(true) },
            onClick = {}
        )
    }
}