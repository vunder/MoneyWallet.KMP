package ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.LocalSubscriptionHelper
import ru.alexeystarchikov.moneywallet.preferences.presentation.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncLicenseStatus
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SynchronizationPreferencesContent(
    viewModel: SynchronizationPreferencesViewModel,
    onLogScreen: () -> Unit,
    onGoBack: () -> Unit
) {
    val snackbarHostState = LocalSnackbarHostState.current
    val localContext = LocalContext.current
    val subscriptionHelper = LocalSubscriptionHelper.current

    LaunchedEffect(Unit) {
        (localContext as? Activity)?.intent?.let { intent ->
            if (intent.extras?.getString("action") == "ResetLicense") {
                intent.removeExtra("action")
                runBlocking {
                    viewModel.resetLicense(localContext)
                }
            }
        }
    }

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

            if (!hasLicense) {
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
                                message = localContext.getString(R.string.prefs_sync_license_error),
                                duration = SnackbarDuration.Indefinite,
                                withDismissAction = true
                            )
                        }
                    }

                    subscriptionHelper.launchBilling(localContext as Activity) {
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
            var showSharedDataWarning by remember { mutableStateOf(false) }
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
                } else if (viewModel.sharedDataEnabled) {
                    showSharedDataWarning = true
                }
            }
            if (showDataUsage) {
                AlertDialog(
                    title = { Text(stringResource(id = R.string.prefs_sync_data_processing)) },
                    text = { Text(stringResource(id = R.string.prefs_sync_data_processing_message)) },
                    confirmButton = {
                        TextButton(onClick = {
                            showDataUsage = false
                            if (viewModel.sharedDataEnabled)
                                showSharedDataWarning = true
                        }) {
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
            if (showSharedDataWarning) {
                BasicAlertDialog(
                    onDismissRequest = { showSharedDataWarning = false },
                    properties = DialogProperties(dismissOnBackPress = false)
                ) {
                    Text(stringResource(id = R.string.prefs_sync_shared_data_warning_title))
                    Text(stringResource(id = R.string.prefs_sync_shared_data_warning_message))

                    TextButton(onClick = {
                        viewModel.disableSharedData()
                        showSharedDataWarning = false
                    }) {
                        Text(stringResource(id = R.string.prefs_sync_shared_data_warning_disable))
                    }
                    TextButton(onClick = { showSharedDataWarning = false }) {
                        Text(stringResource(id = R.string.prefs_sync_shared_data_warning_leave))
                    }
                    TextButton(onClick = {
                        (localContext as? Activity)?.intent?.apply {
                            putExtra("navigateTo", "shared_data_preferences")
                            // Additional flag to disable "sync enabled check" dialog
                            putExtra("fromSync", true)
                        }
                        onGoBack()
                    }) {
                        Text(stringResource(id = R.string.prefs_sync_shared_data_warning_reconfigure))
                    }
                }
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
