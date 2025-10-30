package ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_sync_auto
import moneywallet.composeapp.generated.resources.prefs_sync_auto_period
import moneywallet.composeapp.generated.resources.prefs_sync_auto_period_titles
import moneywallet.composeapp.generated.resources.prefs_sync_auto_wifi_only
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSelector
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableMap

@Composable
fun AutoSyncPreferenceComponent(viewModel: SynchronizationPreferencesViewModel) {
    val enabled = viewModel.autoSyncEnabled.collectAsState()
    val period = viewModel.autoSyncPeriod.collectAsState()
    val wifiOnly = viewModel.autoSyncWifiOnly.collectAsState()

    AutoSyncComponent(
        value = enabled,
        onChange = viewModel::setAutoSyncEnabled
    )

    SyncPeriodComponent(
        value = period,
        enabled = enabled,
        onChange = viewModel::setAutoSyncPeriod
    )

    WifiOnlyComponent(
        value = wifiOnly,
        enabled = enabled,
        onChange = viewModel::setAutoSyncWifiOnly
    )
}

@Composable
fun AutoSyncComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_sync_auto),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun SyncPeriodComponent(
    value: State<SyncPeriod>,
    enabled: State<Boolean>,
    onChange: (SyncPeriod) -> Unit
) {
    val names = stringArrayResource(Res.array.prefs_sync_auto_period_titles)
    val items = SyncPeriod.entries.associateWith { names[it.ordinal] }.toImmutableMap()
    SettingsSelector(
        name = stringResource(Res.string.prefs_sync_auto_period),
        state = value,
        items = items,
        enabled = enabled.value,
        onSave = onChange
    )
}

@Composable
fun WifiOnlyComponent(
    value: State<Boolean>,
    enabled: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_sync_auto_wifi_only),
        state = value,
        enabled = enabled.value,
        onClick = { onChange(!value.value) }
    )
}

@Preview
@Composable
private fun PreviewAutoSyncComponent() {
    AppTheme {
        AutoSyncComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSyncPeriodComponent() {
    AppTheme {
        SyncPeriodComponent(
            value = remember { mutableStateOf(SyncPeriod.FourHours) },
            enabled = remember { mutableStateOf(false) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewWifiOnlyComponent() {
    AppTheme {
        WifiOnlyComponent(
            value = remember { mutableStateOf(true) },
            enabled = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}
