package ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.prefs_sync_data_processing
import moneywallet.composeapp.generated.resources.prefs_sync_data_processing_message
import moneywallet.composeapp.generated.resources.prefs_sync_license_error
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.LocalSubscriptionHelper
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncLicenseStatus

@Composable
fun SynchronizationPreferencesContent(
    modifier: Modifier = Modifier,
    viewModel: SynchronizationPreferencesViewModel,
    onLogScreen: () -> Unit
) {
    val snackbarHostState = LocalSnackbarHostState.current
    val subscriptionHelper = LocalSubscriptionHelper.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        val signedIn by viewModel.signedInFlow.collectAsState(initial = false)
        LaunchedEffect(signedIn) {
            if (!signedIn)
                viewModel.refreshLicenseStatus()
        }

        SyncLicenseComponent(viewModel)

        PrefsDivider()

        SyncSigninComponent(viewModel)

        if (signedIn) {
            val hasLicense by viewModel.licenseStatus
                .map { it is SyncLicenseStatus.FreeSubscription || it is SyncLicenseStatus.Subscription }
                .collectAsState(initial = false)

            if (!hasLicense && subscriptionHelper.isAvailable()) {
                val coroutineScope = rememberCoroutineScope()
                PurchaseSubscriptionComponent {
                    subscriptionHelper.setShowProgressHandler {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                message = it,
                                duration = SnackbarDuration.Indefinite,
                                withDismissAction = true
                            )
                        }
                    }
                    subscriptionHelper.setHideProgressHandler { snackbarHostState.currentSnackbarData?.dismiss() }
                    subscriptionHelper.setErrorHandler {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                message = getString(Res.string.prefs_sync_license_error),
                                duration = SnackbarDuration.Indefinite,
                                withDismissAction = true
                            )
                        }
                    }

                    subscriptionHelper.launchBilling {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                message = it,
                                duration = SnackbarDuration.Long
                            )
//                            val result = snackbarHostState.showSnackbar(
//                                message = localContext.getString(R.string.prefs_purchase_google_error),
//                                duration = SnackbarDuration.Long,
//                                actionLabel = localContext.getString(R.string.prefs_purchase_google_sign_in)
//                            )
//                            if (result == SnackbarResult.ActionPerformed) {
//                                val appPackageName: String =
//                                    localContext.packageName // getPackageName() from Context or Activity object
//                                try {
//                                    localContext.startActivity(
//                                        Intent(
//                                            Intent.ACTION_VIEW,
//                                            Uri.parse("market://details?id=$appPackageName")
//                                        )
//                                    )
//                                } catch (anfe: ActivityNotFoundException) {
//                                    localContext.startActivity(
//                                        Intent(
//                                            Intent.ACTION_VIEW,
//                                            Uri.parse("https://play.google.com/store/apps/details?id=$appPackageName")
//                                        )
//                                    )
//                                }
//                            }
                        }
                    }
                }
            }

            val syncEnabled = viewModel.syncEnabled.collectAsState()
            var showDataUsage by remember { mutableStateOf(false) }
            SyncEnabledComponent(
                state = syncEnabled,
                enabled = hasLicense
            ) {
                val newValue = !viewModel.syncEnabled.value
                viewModel.setSyncEnabled(newValue)
                if (newValue) {
                    CoroutineScope(Dispatchers.IO).launch {
                        if (viewModel.showShowDataProcessingDialog())
                            showDataUsage = true
                    }
                }
            }
            if (showDataUsage) {
                AlertDialog(
                    title = { Text(stringResource(Res.string.prefs_sync_data_processing)) },
                    text = { Text(stringResource(Res.string.prefs_sync_data_processing_message)) },
                    confirmButton = {
                        TextButton(onClick = { showDataUsage = false }) {
                            Text(stringResource(Res.string.dialog_ok))
                        }
                    },
                    onDismissRequest = {
                        showDataUsage = false
                        viewModel.triggerEverShowerDataProcessing()
                    }
                )
            }

            if (syncEnabled.value && hasLicense) {
                PrefsDivider()

                AutoSyncPreferenceComponent(viewModel)

                PrefsDivider()

                SyncStatusComponent(snackbarHostState, viewModel)

                val extendedPreferences by viewModel.extendedPreferences.collectAsState()
                if (extendedPreferences)
                    SyncLogComponent { onLogScreen() }

                PrefsDivider()

                SyncNotificationsComponent(viewModel)
            }
        }
    }
}
