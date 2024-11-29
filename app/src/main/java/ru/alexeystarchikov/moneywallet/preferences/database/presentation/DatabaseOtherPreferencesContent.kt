package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DataUsage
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.database.application.DatabasePreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.database.application.DatabaseResetHelper
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker

@Composable
fun DatabaseOtherPreferencesContent() {
    val viewModel = koinViewModel<DatabasePreferencesViewModel>()
    val autoRunDatabaseCheck = viewModel.autoRunDatabaseCheck.collectAsState()
    val localContext = LocalContext.current

    SettingsGroup(
        name = stringResource(id = R.string.prefs_database_section_other),
        icon = { Icon(Icons.Default.DataUsage, null) }
    ) {
        RunDatabaseCheckAutomaticallyComponent(
            enabled = viewModel.hasAccounts,
            value = autoRunDatabaseCheck,
            onChange = {
                viewModel.setAutoRunDatabaseCheck(it)
                if (it)
                    DatabaseMaintenanceWorker.runPeriodically(localContext)
                else
                    DatabaseMaintenanceWorker.cancelPeriodically(localContext)
            }
        )

        RunDatabaseCheckComponent(enabled = viewModel.hasAccounts) {
            DatabaseMaintenanceWorker.runManually(localContext)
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
                fileSize = LocalContext.current.getDatabasePath("moneywallet.sqlite").length(),
                enabled = !showShrinkProgress,
                onClick = {
                    CoroutineScope(Dispatchers.IO).launch {
                        showShrinkProgress = true
                        oldLength = localContext.getDatabasePath("moneywallet.sqlite").length()
                        viewModel.shrinkDatabase()
                        newLength = localContext.getDatabasePath("moneywallet.sqlite").length()
                        delay(500)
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
                    viewModel.resetDatabase(helper, localContext)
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

        val extendedPreferences by viewModel.extendedPreferences.collectAsState()
        if (extendedPreferences) {
            val coroutineScope = rememberCoroutineScope()
            val snackBar = LocalSnackbarHostState.current

            SettingsClickable(
                name = stringResource(id = R.string.prefs_database_balance_reset),
                description = stringResource(id = R.string.prefs_database_balance_reset_description)
            ) {
                viewModel.resetAccountsBalance()
                snackBar.currentSnackbarData?.dismiss()
                coroutineScope.launch {
                    snackBar.showSnackbar(localContext.getString(R.string.prefs_database_balance_reset_completed))
                }
            }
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
        name = stringResource(id = R.string.prefs_database_autorun_check_title),
        description = stringResource(id = if (enabled) R.string.prefs_database_autorun_check_description else R.string.prefs_database_check_not_available_without_accounts),
        enabled = enabled,
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun RunDatabaseCheckComponent(enabled: Boolean, onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_database_check_title),
        description = stringResource(id = if (enabled) R.string.prefs_database_check_description else R.string.prefs_database_check_not_available_without_accounts),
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
        name = stringResource(id = R.string.prefs_database_shrink),
        description = stringResource(
            id = R.string.prefs_database_shrink_description,
            fileSize / 1024f
        ),
        enabled = enabled,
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
                    id = R.string.prefs_database_shrink_complete,
                    (oldLength - newLength) / 1024f
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.dialog_ok))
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
