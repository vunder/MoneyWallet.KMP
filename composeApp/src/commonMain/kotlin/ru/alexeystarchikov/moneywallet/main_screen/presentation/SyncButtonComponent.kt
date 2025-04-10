package ru.alexeystarchikov.moneywallet.main_screen.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.main_screen.application.MainViewModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState

@Composable
fun SyncButtonComponent(viewModel: MainViewModel) {
//    val localContext = LocalContext.current
    val syncEnabled by viewModel.syncEnabled.collectAsState()
    if (syncEnabled) {
        var running by remember { mutableStateOf(false) }
        LaunchedEffect(true) {
            viewModel.syncInProgress.collect {
                running = it
            }
        }
        val snackbarHost = LocalSnackbarHostState.current
        val coroutineScope = rememberCoroutineScope()
        val authState by viewModel.authState.collectAsState(initial = AuthState.None)
        SyncButton(
            isRunning = running,
            enabled = authState == AuthState.SignedIn && !running,
            onClick = {
                if (!viewModel.launchSync()) {
                    coroutineScope.launch {
                        snackbarHost.showSnackbar("Already running sync")
                    }
                } else {
                    viewModel.launchSync()
                }
            }
        )
    }
}
