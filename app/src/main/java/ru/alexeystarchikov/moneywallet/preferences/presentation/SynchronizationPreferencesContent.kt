package ru.alexeystarchikov.moneywallet.preferences.presentation

import android.content.Context
import android.os.Build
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.domain.SyncLicenseStatus
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.AutoSyncPreferenceComponent
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.PurchaseSubscriptionComponent
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.SyncEnabledComponent
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.SyncLicenseComponent
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.SyncNotificationsComponent
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.SyncSigninComponent
import ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences.SyncStatusComponent
import java.util.Date

@Composable
fun SynchronizationPreferencesContent(
    snackbarHostState: SnackbarHostState,
    viewModel: SynchronizationPreferencesViewModel,
    onGoBack: () -> Unit
) {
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
            val hasLicense by viewModel.licenseStatus
                .map { it is SyncLicenseStatus.FreeSubscription || it is SyncLicenseStatus.Subscription }
                .collectAsState(initial = false)

            if (!hasLicense)
                PurchaseSubscriptionComponent {}

            val syncEnabled = viewModel.syncEnabled.collectAsState()
            var showDataUsage by remember { mutableStateOf(false) }
            SyncEnabledComponent(
                state = syncEnabled,
                enabled = hasLicense
            ) {
                val newValue = !viewModel.syncEnabled.value
                viewModel.setSyncEnabled(newValue)
                if (newValue) {
                    val prefs = localContext.getSharedPreferences("sync_data", Context.MODE_PRIVATE)
                    if (prefs.getLong("ever_asked", 0L) == 0L) {
                        showDataUsage = true
                    }
                }
            }
            if (showDataUsage) {
                AlertDialog(
                    title = { Text(stringResource(id = R.string.prefs_sync_data_processing)) },
                    text = { Text(stringResource(id = R.string.prefs_sync_data_processing_message)) },
                    confirmButton = {
                        TextButton(onClick = { showDataUsage = false }) {
                            Text(stringResource(id = R.string.dialog_ok))
                        }
                    },
                    onDismissRequest = {
                        localContext.getSharedPreferences("sync_data", Context.MODE_PRIVATE)
                            .edit()
                            .putLong("ever_asked", Date().time)
                            .apply()
                        showDataUsage = false
                    }
                )
            }

            if (syncEnabled.value && hasLicense) {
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
