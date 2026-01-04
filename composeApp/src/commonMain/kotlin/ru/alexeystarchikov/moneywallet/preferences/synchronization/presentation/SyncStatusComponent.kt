package ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_info_outlined_24
import moneywallet.composeapp.generated.resources.baseline_sync_24
import moneywallet.composeapp.generated.resources.prefs_sync_button
import moneywallet.composeapp.generated.resources.prefs_sync_button_description
import moneywallet.composeapp.generated.resources.prefs_sync_button_progress
import moneywallet.composeapp.generated.resources.prefs_sync_last_sync_status
import moneywallet.composeapp.generated.resources.prefs_sync_summary_changes
import moneywallet.composeapp.generated.resources.prefs_sync_summary_error
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.models.worklog.Status
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncRunStatus
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.services.TimeService

@Composable
fun SyncStatusComponent(
    snackbarHostState: SnackbarHostState,
    viewModel: SynchronizationPreferencesViewModel
) {
    val lastStatus by viewModel.latestStatusFlow.collectAsState(initial = null)
    val coroutineScope = rememberCoroutineScope()

    var running by remember { mutableStateOf(false) }
    var runInfo by remember { mutableStateOf<SyncRunStatus?>(null) }

    LaunchedEffect(true) {
        viewModel.syncInProgress.collect {
            running = it
        }
    }
    LaunchedEffect(true) {
        viewModel.syncRunStatus.collect {
            runInfo = it
        }
    }

    RunSyncComponent(running, runInfo) {
        if (running) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    message = "Already running sync",
                    duration = SnackbarDuration.Long
                )
            }
        } else {
            viewModel.launchSync()
        }
    }

    if (lastStatus != null) {
        val timeService = koinInject<TimeService>()
        val summary = buildString(500) {
            appendLine(timeService.timeAgo(lastStatus!!.startTime))
            if (lastStatus!!.totalChanges > 0) {
                appendLine(
                    stringResource(
                        Res.string.prefs_sync_summary_changes,
                        lastStatus!!.totalChanges
                    )
                )
            } else if (lastStatus!!.status == Status.Failure) {
                appendLine(stringResource(Res.string.prefs_sync_summary_error))
            }
        }.trim()

        LastSyncStatusComponent(
            status = summary,
            onClick = {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        message = lastStatus!!.summary.ifBlank { "<empty>" },
                        duration = SnackbarDuration.Long,
                        withDismissAction = true
                    )
                }
            }
        )
    }
}

@Composable
fun RunSyncComponent(isRunning: Boolean, runInfo: SyncRunStatus?, onClick: () -> Unit) {
    val progress = runInfo?.progress ?: -1
    val progressMessage = runInfo?.progressMessage
    val summary = when {
        runInfo?.finished != false || !isRunning -> stringResource(Res.string.prefs_sync_button_description)
        !progressMessage.isNullOrEmpty() && progress >= 0 -> "$progressMessage…$progress%"
        progress >= 0 -> "${stringResource(Res.string.prefs_sync_button_progress)}$progress%"
        !progressMessage.isNullOrEmpty() -> progressMessage
        else -> stringResource(Res.string.prefs_sync_button_progress)
    }

    SettingsClickable(
        name = stringResource(Res.string.prefs_sync_button),
        description = summary,
        icon = {
            val infiniteTransition = rememberInfiniteTransition()
            val rotation by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = (if (isRunning) 360f else 0f),
                animationSpec = infiniteRepeatable(
                    animation = tween(2000),
                    repeatMode = RepeatMode.Restart
                )
            )
            Icon(
                painter = painterResource(Res.drawable.baseline_sync_24),
                contentDescription = stringResource(Res.string.prefs_sync_button),
                modifier = Modifier.rotate(rotation)
            )
        },
        enabled = !isRunning,
        onClick = onClick
    )
}

@Composable
fun LastSyncStatusComponent(
    status: String,
    onClick: () -> Unit
) {
    SettingsClickable(
        name = stringResource(Res.string.prefs_sync_last_sync_status),
        description = status,
        icon = { Icon(painterResource(Res.drawable.baseline_info_outlined_24), null) },
        onClick = onClick
    )
}

@Preview
@Composable
fun PreviewRunSyncComponent() {
    AppTheme {
        RunSyncComponent(false, null) {}
    }
}

@Preview
@Composable
fun PreviewRunSyncComponent_Running() {
    AppTheme {
        RunSyncComponent(true, null) {}
    }
}

@Preview
@Composable
fun PreviewLastSyncStatusComponent() {
    AppTheme {
        LastSyncStatusComponent(
            status = "foo",
            onClick = {}
        )
    }
}
