package ru.alexeystarchikov.moneywallet.main_screen.presentation

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor

@Composable
fun mainScreenBackHandler(preferenceAccessor: PreferenceAccessor): (() -> Unit) {
    val exitConfirmation by preferenceAccessor.exitConfirmationFlow.collectAsState(initial = preferenceAccessor.exitConfirmation)

    var enabled by remember { mutableStateOf(exitConfirmation) }

    val snackbarHostState = LocalSnackbarHostState.current
    val coroutineScope = rememberCoroutineScope()
    val localContext = LocalContext.current
    var job: Job? = null
    val returnCallback: () -> Unit = {
        job?.cancel()
        job = null
        enabled = true
        snackbarHostState.currentSnackbarData?.dismiss()
    }

    BackHandler {
        if (!enabled) {
            (localContext as? Activity)?.finish()
        } else {
            enabled = false
            job = coroutineScope.launch {
                delay(3000)
                enabled = true
            }
            coroutineScope.launch {
                job = null
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    localContext.getString(R.string.prefs_confirmations_app_exit_toast),
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    return returnCallback
}
