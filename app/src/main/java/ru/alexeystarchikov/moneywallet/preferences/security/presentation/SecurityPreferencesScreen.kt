package ru.alexeystarchikov.moneywallet.preferences.security.presentation

import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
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

    val localContext = LocalContext.current as FragmentActivity
    val biometricManager = remember { BiometricManager.from(localContext) }
    val status =
        remember { biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) }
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
            BiometricManager.BIOMETRIC_SUCCESS -> {
                FingerprintsComponent(
                    value = useBiometric,
                    enabled = passwordProtection,
                    onChange = {
                        Log.d("", "FingerprintsComponent change $it")
                        if (it) {
                            val biometricPrompt = BiometricPrompt(
                                localContext,
                                object : BiometricPrompt.AuthenticationCallback() {
                                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                        super.onAuthenticationSucceeded(result)
                                        viewModel.setUseBiometric(true)
                                    }

                                    override fun onAuthenticationError(
                                        errorCode: Int, errString: CharSequence
                                    ) {
                                        super.onAuthenticationError(errorCode, errString)
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(errString.toString())
                                        }
                                        Log.d("", "security component $errorCode $errString")
                                        viewModel.setUseBiometric(false)
                                    }
                                })
                            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                                .setTitle(localContext.getString(R.string.prefs_security_biometrics_prompt_title))
                                .setSubtitle(localContext.getString(R.string.prefs_security_biometrics_prompt_subtitle))
                                .setNegativeButtonText(localContext.getString(R.string.dialog_cancel))
                                .build()
                            biometricPrompt.authenticate(promptInfo)
                        } else
                            viewModel.setUseBiometric(false)
                    }
                )
            }

            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE, BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> {
                viewModel.setUseBiometric(false)
            }

            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                viewModel.setUseBiometric(false)
                FingerprintsComponent(
                    value = remember { mutableStateOf(false) },
                    enabled = remember { mutableStateOf(false) },
                    summary = stringResource(id = R.string.prefs_security_biometrics_no_associations),
                    onChange = {}
                )
            }

            else -> {
                LaunchedEffect(Unit) {
                    snackbarHostState.showSnackbar(
                        message = "Unknown Biometric result $status",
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
        name = stringResource(id = R.string.prefs_security_password_protection),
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
        name = stringResource(id = R.string.prefs_security_change_pin),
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
        name = stringResource(id = R.string.prefs_security_biometrics),
        description = summary
            ?: stringResource(id = R.string.prefs_security_biometrics_description),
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
        name = stringResource(id = R.string.prefs_security_protect_quick_input),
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
        name = stringResource(id = R.string.prefs_security_lock_in_background),
        description = stringResource(id = R.string.prefs_security_lock_in_background_description),
        state = value,
        enabled = enabled.value,
        onClick = { onChange(!value.value) }
    )
}

@PreviewLightDark
@Composable
private fun PreviewPasswordProtectionComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        PasswordProtectionComponent(
            value = remember { mutableStateOf(false) },
            onChange = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewChangePinComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ChangePinComponent(
            enabled = remember { mutableStateOf(true) },
            onClick = {}
        )
    }
}

@PreviewLightDark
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

@PreviewLightDark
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

@PreviewLightDark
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
