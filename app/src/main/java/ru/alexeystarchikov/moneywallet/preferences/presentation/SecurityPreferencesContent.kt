package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SecurityPreferencesContent() {
    Column(modifier = Modifier.fillMaxSize()) {
        PasswordProtectionComponent(
            value = remember { mutableStateOf(false) },
            onChange = {}
        )

        ChangePinComponent(
            enabled = remember { mutableStateOf(false) }
        )

        FingerprintsComponent(
            value = remember { mutableStateOf(false) },
            enabled = remember { mutableStateOf(false) }
        )

        ProtectQuickInputComponent(
            value = remember { mutableStateOf(false) },
            enabled = remember { mutableStateOf(false) }
        )

        LockInBackgroundComponent(
            value = remember { mutableStateOf(false) },
            enabled = remember { mutableStateOf(false) }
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
    enabled: State<Boolean>
) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_security_change_pin),
        enabled = enabled.value,
        onClick = {}
    )
}

@Composable
fun FingerprintsComponent(
    value: State<Boolean>,
    enabled: State<Boolean>
) {
    SettingsSwitch(
        icon = { Icon(painterResource(id = R.drawable.ic_fingerprint_black_24dp), null) },
        name = stringResource(id = R.string.prefs_security_biometrics),
        description = stringResource(id = R.string.prefs_security_biometrics_description),
        state = value,
        enabled = enabled.value,
        onClick = {}
    )
}

@Composable
fun ProtectQuickInputComponent(
    value: State<Boolean>,
    enabled: State<Boolean>
) {
    SettingsSwitch(
        name = stringResource(id = R.string.prefs_security_protect_quick_input),
        state = value,
        enabled = enabled.value,
        onClick = {}
    )
}

@Composable
fun LockInBackgroundComponent(
    value: State<Boolean>,
    enabled: State<Boolean>
) {
    SettingsSwitch(
        name = stringResource(id = R.string.prefs_security_lock_in_background),
        description = stringResource(id = R.string.prefs_security_lock_in_background_description),
        state = value,
        enabled = enabled.value,
        onClick = {}
    )
}

@Preview
@Composable
private fun PreviewPasswordProtectionComponent() {
    AppTheme {
        PasswordProtectionComponent(
            value = remember { mutableStateOf(false) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewChangePinComponent() {
    AppTheme {
        ChangePinComponent(
            enabled = remember { mutableStateOf(true) }
        )
    }
}

@Preview
@Composable
private fun PreviewFingerprintsComponent() {
    AppTheme {
        FingerprintsComponent(
            value = remember { mutableStateOf(true) },
            enabled = remember { mutableStateOf(true) }
        )
    }
}

@Preview
@Composable
private fun PreviewProtectQuickInputComponent() {
    AppTheme {
        ProtectQuickInputComponent(
            value = remember { mutableStateOf(false) },
            enabled = remember { mutableStateOf(false) }
        )
    }
}

@Preview
@Composable
private fun PreviewLockInBackgroundComponent() {
    AppTheme {
        LockInBackgroundComponent(
            value = remember { mutableStateOf(true) },
            enabled = remember { mutableStateOf(true) }
        )
    }
}
