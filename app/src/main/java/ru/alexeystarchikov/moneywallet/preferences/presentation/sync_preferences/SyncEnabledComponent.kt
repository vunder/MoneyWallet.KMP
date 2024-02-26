package ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch

@Composable
fun SyncEnabledComponent(state: State<Boolean>, enabled: Boolean, onChange: () -> Unit) {
    SettingsSwitch(
        name = stringResource(id = R.string.prefs_sync_enabled),
        state = state,
        enabled = enabled,
        onClick = onChange
    )
}
