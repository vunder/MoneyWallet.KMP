package ru.alexeystarchikov.moneywallet.preferences.analytics.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_bug_report_24
import moneywallet.composeapp.generated.resources.baseline_warning_24
import moneywallet.composeapp.generated.resources.prefs_analytics_analytics
import moneywallet.composeapp.generated.resources.prefs_analytics_analytics_enabled
import moneywallet.composeapp.generated.resources.prefs_analytics_crashes
import moneywallet.composeapp.generated.resources.prefs_analytics_crashes_enabled
import moneywallet.composeapp.generated.resources.prefs_analytics_request
import moneywallet.composeapp.generated.resources.prefs_analytics_request_description
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.preferences.analytics.application.AnalyticsPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun AnalyticsContent(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<AnalyticsPreferencesViewModel>()
    val crashReports = viewModel.crashReports.collectAsState()
    val sendAnalytics = viewModel.sendAnalytics.collectAsState()
    val hasPermissions = viewModel.hasAnalyticsPermissions()

    Column(modifier = modifier.fillMaxSize()) {
        if (!hasPermissions) {
            SettingsClickable(
                name = stringResource(Res.string.prefs_analytics_request),
                description = stringResource(Res.string.prefs_analytics_request_description),
                onClick = viewModel::requestPermissions
            )
        }
        SettingsGroup(
            name = stringResource(Res.string.prefs_analytics_crashes),
            icon = { Icon(painterResource(Res.drawable.baseline_bug_report_24), null) }
        ) {
            CrashReportsComponent(
                value = crashReports,
                onChange = {
                    viewModel.setCrashReports(it)
                },
                enabled = hasPermissions
            )
        }

        PrefsDivider()

        SettingsGroup(
            name = stringResource(Res.string.prefs_analytics_analytics),
            icon = { Icon(painterResource(Res.drawable.baseline_warning_24), null) }
        ) {
            SendAnalyticsComponent(
                value = sendAnalytics,
                enabled = hasPermissions,
                onChange = {
                    viewModel.setSendAnalytics(it)
                }
            )
        }
    }
}

@Composable
fun CrashReportsComponent(
    value: State<Boolean>,
    enabled: Boolean,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        reserveIconSpace = true,
        name = stringResource(Res.string.prefs_analytics_crashes_enabled),
        state = value,
        onClick = { onChange(!value.value) },
        enabled = enabled
    )
}

@Composable
fun SendAnalyticsComponent(
    value: State<Boolean>,
    enabled: Boolean,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        reserveIconSpace = true,
        name = stringResource(Res.string.prefs_analytics_analytics_enabled),
        state = value,
        enabled = enabled,
        onClick = { onChange(!value.value) }
    )
}

@Preview
@Composable
private fun PreviewCrashReportsComponent() {
    AppTheme {
        CrashReportsComponent(
            value = remember { mutableStateOf(true) },
            enabled = true,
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
            enabled = true,
            onChange = {}
        )
    }
}
