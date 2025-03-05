package ru.alexeystarchikov.moneywallet.main_screen.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.work.WorkInfo
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.main_screen.application.MainViewModel
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import java.util.concurrent.ExecutionException

@Composable
fun SyncButtonComponent(viewModel: MainViewModel) {
    val localContext = LocalContext.current
    val syncEnabled by viewModel.syncEnabled.collectAsState()
    if (syncEnabled) {
        var running by remember { mutableStateOf(false) }
        LaunchedEffect(true) {
            SynchronizationWorker.getWorkInfosFlow(localContext).collect {
                running =
                    it.any { workInfo -> workInfo.state == WorkInfo.State.RUNNING }
            }
        }
        val snackbarHost = LocalSnackbarHostState.current
        val coroutineScope = rememberCoroutineScope()
        val authState by viewModel.authState.collectAsState(initial = AuthState.None)
        SyncButton(
            isRunning = running,
            enabled = authState == AuthState.SignedIn && !running,
            onClick = {
                try {
                    val info = SynchronizationWorker.getWorkInfos(localContext)
                    if (info.any { it.state == WorkInfo.State.RUNNING }) {
                        snackbarHost.currentSnackbarData?.dismiss()
                        coroutineScope.launch {
                            snackbarHost.showSnackbar("Already running sync")
                        }
                    } else {
                        SynchronizationWorker.launchOnce(
                            localContext,
                            userId = viewModel.authUserId,
                            authHeader = viewModel.authHeader,
                            wifiOnly = false
                        )
                    }
                } catch (ignored: ExecutionException) {
                }
            }
        )
    }
}
