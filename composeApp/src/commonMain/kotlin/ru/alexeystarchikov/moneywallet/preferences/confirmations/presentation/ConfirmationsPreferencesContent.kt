package ru.alexeystarchikov.moneywallet.preferences.confirmations.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_confirmations_app_exit
import moneywallet.composeapp.generated.resources.prefs_confirmations_app_exit_description
import moneywallet.composeapp.generated.resources.prefs_confirmations_schedule_execution
import moneywallet.composeapp.generated.resources.prefs_confirmations_transaction_changes_cancellation
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.preferences.confirmations.application.ConfirmationsPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ConfirmationsPreferencesContent(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<ConfirmationsPreferencesViewModel>()
    val exitConfirmation = viewModel.exitConfirmation.collectAsState()
    val scheduledTransactionExecution = viewModel.scheduledTransactionExecution.collectAsState()
    val confirmChangesCancellation = viewModel.confirmChangesCancellation.collectAsState()

    Column(modifier = modifier.fillMaxWidth()) {
        if (currentPlatform.name.startsWith("Android ")) {
            ExitConfirmationComponent(
                value = exitConfirmation,
                onChange = viewModel::setExitConfirmation
            )
        }

        ScheduledTransactionExecutionComponent(
            value = scheduledTransactionExecution,
            onChange = viewModel::setScheduledTransactionExecution
        )

        ConfirmChangesCancellationComponent(
            value = confirmChangesCancellation,
            onChange = viewModel::setConfirmChangesCancellation
        )
    }
}

@Composable
fun ExitConfirmationComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_confirmations_app_exit),
        description = stringResource(Res.string.prefs_confirmations_app_exit_description),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun ScheduledTransactionExecutionComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_confirmations_schedule_execution),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun ConfirmChangesCancellationComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_confirmations_transaction_changes_cancellation),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Preview
@Composable
private fun PreviewExitConfirmationComponent() {
    AppTheme {
        ExitConfirmationComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewScheduledTransactionExecutionComponent() {
    AppTheme {
        ScheduledTransactionExecutionComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewConfirmChangesCancellationComponent() {
    AppTheme {
        ConfirmChangesCancellationComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}
