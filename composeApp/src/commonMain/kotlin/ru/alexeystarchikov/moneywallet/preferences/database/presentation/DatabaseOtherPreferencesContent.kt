package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_data_usage_24
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.prefs_database_autorun_check_description
import moneywallet.composeapp.generated.resources.prefs_database_autorun_check_title
import moneywallet.composeapp.generated.resources.prefs_database_check_description
import moneywallet.composeapp.generated.resources.prefs_database_check_not_available_without_accounts
import moneywallet.composeapp.generated.resources.prefs_database_check_title
import moneywallet.composeapp.generated.resources.prefs_database_reset
import moneywallet.composeapp.generated.resources.prefs_database_reset_description
import moneywallet.composeapp.generated.resources.prefs_database_section_other
import moneywallet.composeapp.generated.resources.prefs_database_shrink
import moneywallet.composeapp.generated.resources.prefs_database_shrink_complete
import moneywallet.composeapp.generated.resources.prefs_database_shrink_description
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.preferences.database.application.DatabasePreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.database.application.DatabaseResetHelper
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun DatabaseOtherPreferencesContent() {
    val viewModel = koinViewModel<DatabasePreferencesViewModel>()
    val hasAccounts by viewModel.hasAccountsFlow.collectAsState(false)
    val autoRunDatabaseCheck = viewModel.autoRunDatabaseCheck.collectAsState()

    SettingsGroup(
        name = stringResource(Res.string.prefs_database_section_other),
        icon = { Icon(painterResource(Res.drawable.baseline_data_usage_24), null) }
    ) {
        RunDatabaseCheckAutomaticallyComponent(
            enabled = hasAccounts,
            value = autoRunDatabaseCheck,
            onChange = {
                viewModel.setAutoRunDatabaseCheck(it)
                if (it)
                    viewModel.runMaintenancePeriodically()
                else
                    viewModel.cancelMaintenancePeriodically()
            }
        )

        RunDatabaseCheckComponent(enabled = hasAccounts) {
            viewModel.runMaintenance()
        }

        var showShrinkResultDialog by remember { mutableStateOf(false) }
        var oldLength by remember { mutableLongStateOf(0) }
        var newLength by remember { mutableLongStateOf(0) }
        if (showShrinkResultDialog) {
            DatabaseSizeChangedDialog(oldLength, newLength) { showShrinkResultDialog = false }
        }

        Box {
            var showShrinkProgress by remember { mutableStateOf(false) }
            if (showShrinkProgress)
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(65.dp)
                        .align(Alignment.Center)
                )
            ShrinkDatabaseComponent(
                fileSize = viewModel.databaseFileSize(),
                enabled = !showShrinkProgress,
                onClick = {
                    CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                        showShrinkProgress = true
                        oldLength = viewModel.databaseFileSize()
                        viewModel.shrinkDatabase()
                        newLength = viewModel.databaseFileSize()
                        delay(500.milliseconds)
                        showShrinkProgress = false
                        showShrinkResultDialog = true
                    }
                }
            )
        }

        var showDatabaseResetDialog by remember { mutableStateOf(false) }
        var showResetProgress by remember { mutableStateOf(false) }
        if (showDatabaseResetDialog) {
            val helper = DatabaseResetHelper().apply {
                value = runBlocking { viewModel.resetSettings.first() }
            }
            DatabaseResetDialog(
                helper = helper,
                onConfirm = {
                    showDatabaseResetDialog = false
                    showResetProgress = true
                    viewModel.setResetSettings(helper.value)
                    viewModel.resetDatabase(helper)
                    showResetProgress = false
                },
                onDismiss = { showDatabaseResetDialog = false }
            )
        }

        Box {
            if (showResetProgress)
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(65.dp)
                        .align(Alignment.Center)
                )
            ResetDatabaseComponent { showDatabaseResetDialog = true }
        }
    }
}

@Composable
fun RunDatabaseCheckAutomaticallyComponent(
    enabled: Boolean,
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_database_autorun_check_title),
        description = stringResource(
            if (enabled)
                Res.string.prefs_database_autorun_check_description
            else
                Res.string.prefs_database_check_not_available_without_accounts
        ),
        enabled = enabled,
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun RunDatabaseCheckComponent(enabled: Boolean, onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(Res.string.prefs_database_check_title),
        description = stringResource(
            if (enabled)
                Res.string.prefs_database_check_description
            else
                Res.string.prefs_database_check_not_available_without_accounts
        ),
        enabled = enabled,
        onClick = onClick
    )
}

@Composable
fun ShrinkDatabaseComponent(
    fileSize: Long,
    enabled: Boolean,
    onClick: () -> Unit
) {
    SettingsClickable(
        name = stringResource(Res.string.prefs_database_shrink),
        description = stringResource(
            Res.string.prefs_database_shrink_description,
            currentPlatform.formatNumber(fileSize / 1024f, 2)
        ),
        enabled = enabled,
        onClick = onClick
    )
}

@Composable
fun ResetDatabaseComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(Res.string.prefs_database_reset),
        description = stringResource(Res.string.prefs_database_reset_description),
        onClick = onClick
    )
}

@Composable
fun DatabaseSizeChangedDialog(
    oldLength: Long,
    newLength: Long,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {},
        text = {
            Text(
                text = stringResource(
                    Res.string.prefs_database_shrink_complete,
                    currentPlatform.formatNumber((oldLength - newLength) / 1024f, 2)
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.dialog_ok))
            }
        }
    )
}

@Preview
@Composable
private fun PreviewRunDatabaseCheckAutomaticallyComponent() {
    AppTheme {
        RunDatabaseCheckAutomaticallyComponent(
            enabled = true,
            value = remember { mutableStateOf(false) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewRunDatabaseCheckComponent() {
    AppTheme {
        RunDatabaseCheckComponent(enabled = false, onClick = {})
    }
}

@Preview
@Composable
private fun PreviewShrinkDatabaseComponent() {
    AppTheme {
        ShrinkDatabaseComponent(
            fileSize = 13344523,
            enabled = true,
            onClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewResetDatabaseComponent() {
    AppTheme {
        ResetDatabaseComponent(onClick = {})
    }
}

@Preview
@Composable
fun PreviewDatabaseSizeChangedDialog() {
    AppTheme {
        DatabaseSizeChangedDialog(
            oldLength = 1000,
            newLength = 223,
            onDismiss = {}
        )
    }
}
