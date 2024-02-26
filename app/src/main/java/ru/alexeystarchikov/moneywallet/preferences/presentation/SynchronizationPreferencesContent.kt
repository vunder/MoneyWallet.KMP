package ru.alexeystarchikov.moneywallet.preferences.presentation

import android.os.Build
import android.util.Log
import androidx.appcompat.app.AlertDialog
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon.Companion.Text
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.AutoSyncPreferenceComponent
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.SyncEnabledComponent
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.SyncLicenseComponent
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.SyncNotificationsComponent
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.SyncSigninComponent
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.SyncStatusComponent

@Composable
fun SynchronizationPreferencesContent(
    snackbarHostState: SnackbarHostState,
    viewModel: SynchronizationPreferencesViewModel,
    onGoBack: () -> Unit
) {
    val syncEnabled = viewModel.syncEnabled.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            AlertDialog(
                properties = DialogProperties(dismissOnClickOutside = false),
                onDismissRequest = onGoBack,
                title = { Text(text = stringResource(id = R.string.prefs_sync_min_sdk_title)) },
                text = {
                    Text(
                        text = stringResource(
                            id = R.string.prefs_sync_min_sdk_message,
                            Build.VERSION.RELEASE
                        )
                    )
                },
                confirmButton = {
                    TextButton(onClick = onGoBack) {
                        Text(text = stringResource(id = R.string.dialog_ok))
                    }
                }
            )
            return
        }
        val localContext = LocalContext.current
        val signedIn by viewModel.signedInFlow.collectAsState(initial = false)
        LaunchedEffect(signedIn) {
            viewModel.refreshLicenseStatus(localContext)
        }

        SyncLicenseComponent(viewModel)

        PrefsDivider()

        SyncSigninComponent(viewModel)

        if (signedIn) {
            SyncEnabledComponent(syncEnabled) { viewModel.setSyncEnabled(it) }

            if (syncEnabled.value) {
                PrefsDivider()

                AutoSyncPreferenceComponent(viewModel)

                PrefsDivider()

                SyncStatusComponent(snackbarHostState, viewModel)

                PrefsDivider()

                SyncNotificationsComponent(viewModel)
            }
        }
    }
}
