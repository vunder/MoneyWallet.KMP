package ru.alexeystarchikov.moneywallet.preferences.app.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_data_object_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun GetAppLogsComponent(
    visibility: State<Boolean>,
    onClick: () -> Unit
) {
    if (visibility.value)
        SettingsClickable(
            icon = { Icon(painterResource(Res.drawable.baseline_data_object_24), null) },
            name = "Get app logs",
            onClick = onClick
        )
}

@Composable
private fun PreviewGetAppLogsComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        GetAppLogsComponent(
            visibility = remember { mutableStateOf(true) },
            onClick = {}
        )
    }
}
