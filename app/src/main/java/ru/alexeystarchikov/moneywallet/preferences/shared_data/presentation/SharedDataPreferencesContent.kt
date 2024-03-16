package ru.alexeystarchikov.moneywallet.preferences.shared_data.presentation

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.presentation.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsText
import ru.alexeystarchikov.moneywallet.preferences.shared_data.application.SharedDataPreferencesViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.util.Date

@Composable
fun SharedDataPreferencesContent(
    viewModel: SharedDataPreferencesViewModel,
    isProVersion: Boolean,
    onShowQuotaWarning: (Long) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var signedIn by remember { mutableStateOf(false) }

    if (isProVersion) {
        SideEffect {
            coroutineScope.launch {
                signedIn = viewModel.init()
                if (signedIn) {
                    viewModel.checkRegistration()
                }
            }
        }
    }

    val enabled = viewModel.enabled.collectAsState()
    val subscribers by viewModel.subscribers.collectAsState()
    Column(modifier = Modifier.fillMaxWidth()) {
        CloudProviderComponent(
            enabled = isProVersion,
            signedIn = signedIn,
            noSubscribers = subscribers.isEmpty(),
            featureDisabled = !enabled.value,
            onClick = {
                coroutineScope.launch {
                    signedIn = viewModel.init()
                    val quota = viewModel.getQuota()
                    if (quota.remaining <= 10_000_000)
                        onShowQuotaWarning(quota.remaining)
                }
            }
        )

        if (signedIn) {
            var showSignOutDialog by remember { mutableStateOf(false) }
            if (showSignOutDialog) {
                AlertDialog(
                    title = { Text(stringResource(id = R.string.prefs_shared_data_cloud_provider_sign_out)) },
                    text = { Text(stringResource(id = R.string.prefs_shared_data_cloud_provider_sign_out_ask)) },
                    dismissButton = {
                        TextButton(onClick = { showSignOutDialog = false }) {
                            Text(stringResource(id = R.string.dialog_no))
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            showSignOutDialog = false
                            coroutineScope.launch {
                                viewModel.signOut()
                            }
                        }) {
                            Text(stringResource(id = R.string.prefs_shared_data_cloud_provider_sign_out))
                        }
                    },
                    onDismissRequest = { showSignOutDialog = false }
                )
            }
            SettingsClickable(
                name = stringResource(id = R.string.prefs_shared_data_cloud_provider_sign_out),
                onClick = { showSignOutDialog = true }
            )
        }

        SettingsGroup(
            name = stringResource(id = R.string.prefs_shared_data_settings),
            description = stringResource(id = R.string.prefs_shared_data_configure_description)
        ) {
            val deviceName = viewModel.deviceName.collectAsState()
            val snackbarHostState = LocalSnackbarHostState.current
            val localContext = LocalContext.current
            var showDataProcessingDialog by remember { mutableStateOf(false) }
            if (showDataProcessingDialog) {
                AlertDialog(
                    title = { Text(stringResource(id = R.string.prefs_shared_data_data_processing)) },
                    text = { Text(stringResource(id = R.string.prefs_shared_data_data_processing_message)) },
                    confirmButton = {
                        TextButton(onClick = {
                            showDataProcessingDialog = false
                            val prefs =
                                localContext.getSharedPreferences(
                                    "shared_data",
                                    Context.MODE_PRIVATE
                                )
                            prefs.edit().putLong("ever_asked", Date().time).apply()
                        }) {
                            Text(stringResource(id = R.string.dialog_ok))
                        }
                    },
                    onDismissRequest = {
                        showDataProcessingDialog = false
                        val prefs =
                            localContext.getSharedPreferences("shared_data", Context.MODE_PRIVATE)
                        prefs.edit().putLong("ever_asked", Date().time).apply()
                    }
                )
            }
            SettingsSwitch(
                name = stringResource(id = R.string.prefs_shared_data),
                state = enabled,
                enabled = signedIn,
                onClick = {
                    val prefs =
                        localContext.getSharedPreferences("shared_data", Context.MODE_PRIVATE)
                    if (prefs.getLong("ever_asked", 0L) == 0L) {
                        showDataProcessingDialog = true
                    }

                    val newEnabled = !enabled.value
                    viewModel.setEnabled(newEnabled)
                    coroutineScope.launch {
                        if (newEnabled) {
                            snackbarHostState.showSnackbar("Registering device \"${deviceName}\"...")
                            val registered = viewModel.register()
                            snackbarHostState.showSnackbar(if (registered) "Registered with device name \"$deviceName\"!" else "Error while registering device \"$deviceName\"")
                            if (registered) {
                                val quota = viewModel.getQuota()
                                if (quota.remaining <= 10_000_000)
                                    onShowQuotaWarning(quota.remaining)
                            } else {
                                viewModel.setEnabled(false)
                            }
                        } else {
                            snackbarHostState.showSnackbar("Unregistering device \"${deviceName}\"...")
                            val unregistered = viewModel.unregister()
                            snackbarHostState.showSnackbar(if (unregistered) "Unregistered with device name \"$deviceName\"!" else "Error while unregistering device \"$deviceName\"")
                        }
                    }
                }
            )

            SettingsText(
                name = stringResource(id = R.string.prefs_shared_data_dialog_device_name),
                state = deviceName,
                enabled = signedIn && enabled.value,
                onSave = {
                    viewModel.setDeviceName(it)
                    if (enabled.value) {
                        coroutineScope.launch {
                            val registered = viewModel.register()
                            snackbarHostState.showSnackbar(if (registered) "Registered with device name \"$deviceName\"!" else "Error while registering device \"$deviceName\"")
                            if (!registered) {
                                viewModel.setEnabled(false)
                            }
                        }
                    }
                }
            )

            SharedDataSubscribersComponent(
                enabled = signedIn && enabled.value,
                subscribers = subscribers,
                deviceName = deviceName.value,
                onGetSubscribers = viewModel::getAvailableSubscribers,
                onItemsChanged = viewModel::setSubscribers
            )

            val wifiOnly = viewModel.useWifi.collectAsState()
            SettingsSwitch(
                name = stringResource(id = R.string.prefs_shared_data_dialog_wifi_only),
                state = wifiOnly,
                enabled = signedIn && enabled.value,
                description = stringResource(id = if (wifiOnly.value) R.string.prefs_shared_data_dialog_wifi_only_on else R.string.prefs_shared_data_dialog_wifi_only_off),
                onClick = { viewModel.setUseWifi(!wifiOnly.value) }
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewSharedDataPreferencesContent() {
    AppTheme {
//        SharedDataPreferencesContent()
    }
}
