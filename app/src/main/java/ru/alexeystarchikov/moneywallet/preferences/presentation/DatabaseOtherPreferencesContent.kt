package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.application.DatabasePreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker

@Composable
fun DatabaseOtherPreferencesContent() {
    val viewModel = hiltViewModel<DatabasePreferencesViewModel>()
    val autoRunDatabaseCheck = viewModel.autoRunDatabaseCheck.collectAsState()
    val localContext = LocalContext.current

    SettingsGroup(
        name = stringResource(id = R.string.prefs_database_section_other),
        icon = { Icon(painterResource(id = R.drawable.ic_data_usage_black_24dp), null) }
    ) {
        RunDatabaseCheckAutomaticallyComponent(
            value = autoRunDatabaseCheck,
            onChange = {
                viewModel.setAutoRunDatabaseCheck(it)
                if (it)
                    DatabaseMaintenanceWorker.runPeriodically(localContext)
                else
                    DatabaseMaintenanceWorker.cancelPeriodically(localContext)
            }
        )
        RunDatabaseCheckComponent {}
        ShrinkDatabaseComponent {}
        ResetDatabaseComponent {}
    }
}

@Composable
fun RunDatabaseCheckAutomaticallyComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(id = R.string.prefs_database_autorun_check_title),
        description = stringResource(id = R.string.prefs_database_autorun_check_description),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun RunDatabaseCheckComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_database_check_title),
        description = stringResource(id = R.string.prefs_database_check_description),
        onClick = onClick
    )
}

@Composable
fun ShrinkDatabaseComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_database_shrink),
        onClick = onClick
    )
}

@Composable
fun ResetDatabaseComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_database_reset),
        description = stringResource(id = R.string.prefs_database_reset_description),
        onClick = onClick
    )
}

@Preview
@Composable
private fun PreviewRunDatabaseCheckAutomaticallyComponent() {
    AppTheme {
        RunDatabaseCheckAutomaticallyComponent(
            value = remember { mutableStateOf(false) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewRunDatabaseCheckComponent() {
    AppTheme {
        RunDatabaseCheckComponent(onClick = {})
    }
}

@Preview
@Composable
private fun PreviewShrinkDatabaseComponent() {
    AppTheme {
        ShrinkDatabaseComponent(onClick = {})
    }
}

@Preview
@Composable
private fun PreviewResetDatabaseComponent() {
    AppTheme {
        ResetDatabaseComponent(onClick = {})
    }
}