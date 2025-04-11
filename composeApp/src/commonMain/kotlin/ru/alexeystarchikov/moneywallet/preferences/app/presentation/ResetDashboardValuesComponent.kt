package ru.alexeystarchikov.moneywallet.preferences.app.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_app_dashboard_reset
import moneywallet.composeapp.generated.resources.prefs_app_dashboard_reset_description
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ResetDashboardValuesComponent(
    visibility: State<Boolean>,
    onClick: () -> Unit
) {
    if (visibility.value)
        SettingsClickable(
            icon = { Icon(Icons.Default.ClearAll, null) },
            name = stringResource(Res.string.prefs_app_dashboard_reset),
            description = stringResource(Res.string.prefs_app_dashboard_reset_description),
            onClick = onClick
        )
}

//@PreviewLightDark
@Composable
private fun PreviewResetDashboardValuesComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ResetDashboardValuesComponent(
            visibility = remember { mutableStateOf(true) },
            onClick = {}
        )
    }
}