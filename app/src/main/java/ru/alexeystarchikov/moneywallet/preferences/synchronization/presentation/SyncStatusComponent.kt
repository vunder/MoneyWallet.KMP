package ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation

import android.text.format.DateUtils
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.work.WorkInfo
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.worklog.Status
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ExecutionException
import kotlin.math.max

@Composable
fun SyncStatusComponent(
    snackbarHostState: SnackbarHostState,
    viewModel: SynchronizationPreferencesViewModel
) {
    val lastStatus by viewModel.latestStatusFlow.collectAsState(initial = null)
    val extendedPreferences by viewModel.extendedPreferences.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val localContext = LocalContext.current

    var running by remember { mutableStateOf(false) }
    var runInfo by remember { mutableStateOf<WorkInfo?>(null) }

    LaunchedEffect(true) {
        SynchronizationWorker.getWorkInfosFlow(localContext).collect {
            runInfo = it.maxByOrNull { workInfo ->
                max(
                    workInfo.progress.getLong("LAST_EXECUTED_TIME", 0),
                    workInfo.outputData.getLong("LAST_EXECUTED_TIME", 0)
                )
            }
            running = it.any { workInfo -> workInfo.state == WorkInfo.State.RUNNING }
        }
    }

    RunSyncComponent(running, runInfo) {
        try {
            if (running) {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        message = "Already running sync",
                        duration = SnackbarDuration.Long
                    )
                }
            } else {
                SynchronizationWorker.launchOnce(
                    localContext,
                    userId = viewModel.userId,
                    authHeader = viewModel.authHeader,
                    wifiOnly = false
                )
            }
        } catch (ignored: ExecutionException) {
        }
    }

    if (lastStatus != null) {
        val summary = buildString(500) {
            appendLine(
                DateUtils.getRelativeTimeSpanString(
                    lastStatus!!.startTime.time,
                    Calendar.getInstance(Locale.getDefault()).time.time,
                    DateUtils.MINUTE_IN_MILLIS,
                    DateUtils.FORMAT_ABBREV_ALL
                )
            )
            if (lastStatus!!.totalChanges > 0) {
                appendLine(
                    stringResource(
                        id = R.string.prefs_sync_summary_changes,
                        lastStatus!!.totalChanges
                    )
                )
            } else if (lastStatus!!.status == Status.Failure) {
                appendLine(stringResource(id = R.string.prefs_sync_summary_error))
            }
        }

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

    if (extendedPreferences)
        SyncLogComponent {
            ///TODO: Show sync log
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    message = "need to show log!!!",
                    duration = SnackbarDuration.Long
                )
            }
        }
}

@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
fun RunSyncComponent(isRunning: Boolean, runInfo: WorkInfo?, onClick: () -> Unit) {
    val image = AnimatedImageVector.animatedVectorResource(R.drawable.ic_sync_animated)
    val progress = runInfo?.progress?.getInt(SynchronizationWorker.PROGRESS_VALUE, -1) ?: -1
    val progressMessage = runInfo?.progress?.getString(SynchronizationWorker.PROGRESS_MESSAGE)
    val summary = when {
        runInfo?.state?.isFinished != false || !isRunning -> stringResource(R.string.prefs_sync_button_description)
        !progressMessage.isNullOrEmpty() && progress >= 0 -> "$progressMessage…$progress%"
        progress >= 0 -> "${stringResource(R.string.prefs_sync_button_progress)}$progress%"
        !progressMessage.isNullOrEmpty() -> progressMessage
        else -> stringResource(R.string.prefs_sync_button_progress)
    }

    SettingsClickable(
        name = stringResource(id = R.string.prefs_sync_button),
        description = summary,
        icon = {
            Icon(
                painter = rememberAnimatedVectorPainter(image, isRunning),
                contentDescription = null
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
        name = stringResource(id = R.string.prefs_sync_last_sync_status),
        description = status,
        icon = { Icon(Icons.Outlined.Info, null) },
        onClick = onClick
    )
}

@Composable
fun SyncLogComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_sync_view_sync_log),
        icon = { Icon(Icons.AutoMirrored.Filled.List, null) },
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

@Preview
@Composable
fun PreviewSyncLogComponent() {
    AppTheme {
        SyncLogComponent {}
    }
}
