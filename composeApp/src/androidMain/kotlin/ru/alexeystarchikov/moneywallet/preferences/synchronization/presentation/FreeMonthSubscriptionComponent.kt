package ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun FreeMonthSubscriptionComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_sync_get_free),
        description = stringResource(id = R.string.prefs_sync_get_free_description),
        onClick = onClick
    )
}

@PreviewLightDark
@Composable
fun PreviewFreeMonthSubscriptionComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        FreeMonthSubscriptionComponent {}
    }
}
