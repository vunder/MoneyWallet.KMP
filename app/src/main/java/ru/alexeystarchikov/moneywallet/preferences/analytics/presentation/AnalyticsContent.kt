package ru.alexeystarchikov.moneywallet.preferences.analytics.presentation

import android.app.Activity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.analytics.application.AnalyticsPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun AnalyticsContent(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<AnalyticsPreferencesViewModel>()
    val crashReports = viewModel.crashReports.collectAsState()
    val sendAnalytics = viewModel.sendAnalytics.collectAsState()

    Column(modifier = modifier.fillMaxSize()) {
        val snackbarHostState = LocalSnackbarHostState.current
        val coroutineScope = rememberCoroutineScope()
        val context = LocalContext.current
        val activity = LocalContext.current as? Activity

        val prefsChangedAction = {
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = context.getString(R.string.prefs_app_analytics_restart_app_message),
                    actionLabel = context.getString(R.string.prefs_app_analytics_close_app)
                )
                if (result == SnackbarResult.ActionPerformed)
                    activity?.finish()
            }
        }

        SettingsGroup(
            name = stringResource(id = R.string.prefs_app_analytics_crashes),
            icon = { Icon(Icons.Default.BugReport, null) }
        ) {
            CrashReportsComponent(
                value = crashReports,
                onChange = {
                    viewModel.setCrashReports(it)
                    prefsChangedAction.invoke()
                }
            )
        }

        PrefsDivider()

        SettingsGroup(
            name = stringResource(id = R.string.prefs_app_analytics_analytics),
            icon = { Icon(Icons.Default.Warning, null) }
        ) {
            SendAnalyticsComponent(
                value = sendAnalytics,
                enabled = crashReports,
                onChange = {
                    viewModel.setSendAnalytics(it)
                    prefsChangedAction.invoke()
                }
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
        reserveIconSpace = true,
        name = stringResource(id = R.string.prefs_app_analytics_crashes_enabled),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun SendAnalyticsComponent(
    value: State<Boolean>,
    enabled: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        reserveIconSpace = true,
        name = stringResource(id = R.string.prefs_app_analytics_analytics_enabled),
        state = value,
        enabled = enabled.value,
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
private fun PreviewSendAnalyticsComponent() {
    AppTheme {
        SendAnalyticsComponent(
            value = remember { mutableStateOf(true) },
            enabled = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}
