package ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_list_24
import moneywallet.composeapp.generated.resources.prefs_sync_view_sync_log
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SyncLogComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(Res.string.prefs_sync_view_sync_log),
        icon = { Icon(painterResource(Res.drawable.baseline_list_24), null) },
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
