package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.application.AnalyticsPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.EmptyIcon
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun AnalyticsContent() {
    val viewModel = hiltViewModel<AnalyticsPreferencesViewModel>()
    val crashReports = viewModel.crashReports.collectAsState()
    val autoSendCrashReports = viewModel.autoSendCrashReports.collectAsState()
    val sendAnalytics = viewModel.sendAnalytics.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        SettingsGroup(
            name = stringResource(id = R.string.prefs_app_analytics_crashes),
            icon = { Icon(painterResource(id = R.drawable.ic_bug_report_24dp), null) }
        ) {
            CrashReportsComponent(
                value = crashReports,
                onChange = viewModel::setCrashReports
            )

            AutoSendCrashReportsComponent(
                value = autoSendCrashReports,
                enabled = crashReports,
                onChange = viewModel::setAutoSendCrashReports
            )
        }

        PrefsDivider()

        SettingsGroup(
            name = stringResource(id = R.string.prefs_app_analytics_analytics),
            icon = { Icon(Icons.Default.Warning, null) }
        ) {
            SendAnalyticsComponent(
                value = sendAnalytics,
                onChange = viewModel::setSendAnalytics
            )
        }
    }
}

@Composable
fun CrashReportsComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        icon = { EmptyIcon() },
        name = stringResource(id = R.string.prefs_app_analytics_crashes_enabled),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun AutoSendCrashReportsComponent(
    value: State<Boolean>,
    enabled: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        icon = { EmptyIcon() },
        name = stringResource(id = R.string.prefs_app_analytics_crashes_auto_send),
        state = value,
        enabled = enabled.value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun SendAnalyticsComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        icon = { EmptyIcon() },
        name = stringResource(id = R.string.prefs_app_analytics_analytics_enabled),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Preview
@Composable
private fun PreviewCrashReportsComponent() {
    AppTheme {
        CrashReportsComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewAutoSendCrashReportsComponent() {
    AppTheme {
        AutoSendCrashReportsComponent(
            value = remember { mutableStateOf(true) },
            enabled = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSendAnalyticsComponent() {
    AppTheme {
        SendAnalyticsComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}
