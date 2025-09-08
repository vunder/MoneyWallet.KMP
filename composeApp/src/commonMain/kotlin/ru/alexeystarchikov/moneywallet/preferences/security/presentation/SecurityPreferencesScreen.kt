package ru.alexeystarchikov.moneywallet.preferences.security.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_security_biometrics
import moneywallet.composeapp.generated.resources.prefs_security_biometrics_description
import moneywallet.composeapp.generated.resources.prefs_security_biometrics_no_associations
import moneywallet.composeapp.generated.resources.prefs_security_change_pin
import moneywallet.composeapp.generated.resources.prefs_security_lock_in_background
import moneywallet.composeapp.generated.resources.prefs_security_lock_in_background_description
import moneywallet.composeapp.generated.resources.prefs_security_password_protection
import moneywallet.composeapp.generated.resources.prefs_security_protect_quick_input
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.biometrics.BiometricResult
import ru.alexeystarchikov.moneywallet.biometrics.BiometricSystemManager
import ru.alexeystarchikov.moneywallet.biometrics.BiometricsAvailability
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.preferences.security.application.SecurityPreferencesViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SecurityPreferencesScreen(
    modifier: Modifier = Modifier,
    viewModel: SecurityPreferencesViewModel,
    onSecurityEnableChanged: (Boolean) -> Unit,
    onChangePin: () -> Unit
) {
    val passwordProtection = viewModel.passwordProtection.collectAsState()
    val lockInBackground = viewModel.lockInBackground.collectAsState()
    val useBiometric = viewModel.useBiometric.collectAsState()
    val snackbarHostState = LocalSnackbarHostState.current

    val biometricManager = koinInject<BiometricSystemManager>()
    val status = remember { biometricManager.getAvailability() }
    val coroutineScope = rememberCoroutineScope()

    Column(modifier = modifier.fillMaxSize()) {
        PasswordProtectionComponent(
            value = passwordProtection,
            onChange = onSecurityEnableChanged
        )

        ChangePinComponent(
            enabled = passwordProtection,
            onClick = onChangePin
        )

        when (status) {
            BiometricsAvailability.Available -> {
                FingerprintsComponent(
                    value = useBiometric,
                    enabled = passwordProtection,
                    onChange = {
                        coroutineScope.launch {
                            biometricManager.authenticationResult.collect { result ->
                                if (result is BiometricResult.Success)
                                    viewModel.setUseBiometric(it)
                                else {
                                    viewModel.setUseBiometric(useBiometric.value)
                                    if (result is BiometricResult.Error)
                                        snackbarHostState.showSnackbar(result.error)
                                }
                                cancel()
                            }
                        }
                        coroutineScope.launch {
                            biometricManager.tryToAuthenticate()
                        }
                    }
                )
            }

            BiometricsAvailability.HardwareNotAvailable, BiometricsAvailability.NoHardware -> {
                viewModel.setUseBiometric(false)
            }

            BiometricsAvailability.NotEnrolled -> {
                viewModel.setUseBiometric(false)
                FingerprintsComponent(
                    value = remember { mutableStateOf(false) },
                    enabled = remember { mutableStateOf(false) },
                    summary = stringResource(Res.string.prefs_security_biometrics_no_associations),
                    onChange = {}
                )
            }

            is BiometricsAvailability.UnknownStatus -> {
                LaunchedEffect(Unit) {
                    snackbarHostState.showSnackbar(
                        message = "Unknown Biometric result: ${status.error}",
                        duration = SnackbarDuration.Short
                    )
                }
            }
        }

//        ProtectQuickInputComponent(
//            value = remember { mutableStateOf(false) },
//            enabled = passwordProtection
//        )

        LockInBackgroundComponent(
            value = lockInBackground,
            enabled = passwordProtection,
            onChange = viewModel::setLockInBackground
        )
    }
}

@Composable
fun PasswordProtectionComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_security_password_protection),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun ChangePinComponent(
    enabled: State<Boolean>,
    onClick: () -> Unit
) {
    SettingsClickable(
        name = stringResource(Res.string.prefs_security_change_pin),
        enabled = enabled.value,
        onClick = onClick
    )
}

@Composable
fun FingerprintsComponent(
    value: State<Boolean>,
    enabled: State<Boolean>,
    summary: String? = null,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        icon = Icons.Default.Fingerprint,
        name = stringResource(Res.string.prefs_security_biometrics),
        description = summary
            ?: stringResource(Res.string.prefs_security_biometrics_description),
        state = value,
        enabled = enabled.value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun ProtectQuickInputComponent(
    value: State<Boolean>,
    enabled: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_security_protect_quick_input),
        state = value,
        enabled = enabled.value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun LockInBackgroundComponent(
    value: State<Boolean>,
    enabled: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_security_lock_in_background),
        description = stringResource(Res.string.prefs_security_lock_in_background_description),
        state = value,
        enabled = enabled.value,
        onClick = { onChange(!value.value) }
    )
}

@Preview
@Composable
private fun PreviewPasswordProtectionComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        PasswordProtectionComponent(
            value = remember { mutableStateOf(false) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewChangePinComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ChangePinComponent(
            enabled = remember { mutableStateOf(true) },
            onClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewFingerprintsComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        FingerprintsComponent(
            value = remember { mutableStateOf(true) },
            enabled = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewProtectQuickInputComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ProtectQuickInputComponent(
            value = remember { mutableStateOf(false) },
            enabled = remember { mutableStateOf(false) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewLockInBackgroundComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        LockInBackgroundComponent(
            value = remember { mutableStateOf(true) },
            enabled = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}
