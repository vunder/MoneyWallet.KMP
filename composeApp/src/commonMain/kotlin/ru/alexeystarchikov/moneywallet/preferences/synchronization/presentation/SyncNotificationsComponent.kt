package ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_notifications_24
import moneywallet.composeapp.generated.resources.prefs_sync_notifications_settings
import moneywallet.composeapp.generated.resources.prefs_sync_notifications_show_only_with_results
import moneywallet.composeapp.generated.resources.prefs_sync_notifications_show_only_with_results_summary
import moneywallet.composeapp.generated.resources.prefs_sync_notifications_show_results
import moneywallet.composeapp.generated.resources.prefs_sync_notifications_show_results_summary
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SyncNotificationsComponent(viewModel: SynchronizationPreferencesViewModel) {
    val showSyncResult = viewModel.showResults.collectAsState()
    val showSyncNotificationsWithResultsOnly =
        viewModel.showSyncNotificationsWithResultsOnly.collectAsState()

    SettingsGroup(
        name = stringResource(Res.string.prefs_sync_notifications_settings),
        icon = { Icon(painterResource(Res.drawable.baseline_notifications_24), null) }
    ) {
        ShowSyncResultsComponent(
            value = showSyncResult,
            onChange = viewModel::setShowResults
        )

        ShowResultsOnlyComponent(
            value = showSyncNotificationsWithResultsOnly,
            enabled = showSyncResult,
            onChange = viewModel::setShowSyncNotificationsWithResultsOnly
        )
    }
}

@Composable
fun ShowSyncResultsComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_sync_notifications_show_results),
        description = stringResource(Res.string.prefs_sync_notifications_show_results_summary),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun ShowResultsOnlyComponent(
    value: State<Boolean>,
    enabled: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_sync_notifications_show_only_with_results),
        description = stringResource(Res.string.prefs_sync_notifications_show_only_with_results_summary),
        state = value,
        enabled = enabled.value,
        onClick = { onChange(!value.value) }
    )
}

@Preview
@Composable
private fun PreviewShowSyncResultsComponent() {
    AppTheme {
        ShowSyncResultsComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewShowResultsOnlyComponent() {
    AppTheme {
        ShowResultsOnlyComponent(
            value = remember { mutableStateOf(false) },
            enabled = remember { mutableStateOf(false) },
            onChange = {}
        )
    }
}
