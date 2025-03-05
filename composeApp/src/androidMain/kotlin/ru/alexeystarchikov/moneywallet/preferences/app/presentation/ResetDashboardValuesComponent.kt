package ru.alexeystarchikov.moneywallet.preferences.app.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.R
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
            name = stringResource(R.string.prefs_app_dashboard_reset),
            description = stringResource(R.string.prefs_app_dashboard_reset_description),
            onClick = onClick
        )
}

@PreviewLightDark
@Composable
private fun PreviewResetDashboardValuesComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ResetDashboardValuesComponent(
            visibility = remember { mutableStateOf(true) },
            onClick = {}
        )
    }
}