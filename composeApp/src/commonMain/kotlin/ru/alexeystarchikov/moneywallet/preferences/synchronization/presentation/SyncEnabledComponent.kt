package ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_sync_enabled
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch

@Composable
fun SyncEnabledComponent(state: State<Boolean>, enabled: Boolean, onChange: () -> Unit) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_sync_enabled),
        state = state,
        enabled = enabled,
        onClick = onChange
    )
}
