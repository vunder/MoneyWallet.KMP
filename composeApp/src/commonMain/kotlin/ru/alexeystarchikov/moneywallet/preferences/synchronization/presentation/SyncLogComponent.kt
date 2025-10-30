package ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_sync_view_sync_log
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SyncLogComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(Res.string.prefs_sync_view_sync_log),
        icon = { Icon(Icons.AutoMirrored.Filled.List, null) },
        onClick = onClick
    )
}

@Preview
@Composable
private fun PreviewSyncLogComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        SyncLogComponent {}
    }
}
