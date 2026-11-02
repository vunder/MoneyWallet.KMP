package ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_login_24
import moneywallet.composeapp.generated.resources.baseline_logout_24
import moneywallet.composeapp.generated.resources.prefs_sync_provider
import moneywallet.composeapp.generated.resources.prefs_sync_sign_in
import moneywallet.composeapp.generated.resources.prefs_sync_sign_out
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSelector
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncAuthProvider
import ru.alexeystarchikov.moneywallet.toImmutableMap

@Composable
fun SyncSigninComponent(viewModel: SynchronizationPreferencesViewModel) {
    val signedIn by viewModel.signedInFlow.collectAsState(initial = false)
    val signingIn by viewModel.signingInFlow.collectAsState(initial = false)
    val authProvider = viewModel.authProvider.collectAsState()

    SyncProviderComponent(
        value = authProvider,
        enabled = !signedIn && !signingIn,
        onChange = { viewModel.setAuthProvider(it) }
    )

    if (!signedIn) {
        SigninComponent(!signingIn) {
            viewModel.signIn()
        }
    } else {
        SignoutComponent {
            viewModel.signOut()
        }

    }
}

@Composable
fun SyncProviderComponent(
    value: State<SyncAuthProvider>,
    enabled: Boolean,
    onChange: (SyncAuthProvider) -> Unit
) {
    val providerValues = SyncAuthProvider.entries.associateWith { it.name }.toImmutableMap()
    SettingsSelector(
        name = stringResource(Res.string.prefs_sync_provider),
        enabled = enabled,
        state = value,
        items = providerValues,
        onSave = onChange
    )
}

@Composable
fun SigninComponent(enabled: Boolean, onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(Res.string.prefs_sync_sign_in),
        icon = { Icon(painterResource(Res.drawable.baseline_login_24), null) },
        enabled = enabled,
        onClick = onClick
    )
}

@Composable
fun SignoutComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(Res.string.prefs_sync_sign_out),
        icon = { Icon(painterResource(Res.drawable.baseline_logout_24), null) },
        onClick = onClick
    )
}

@Preview
@Composable
private fun PreviewSyncProviderComponent_Microsoft() {
    AppTheme {
        SyncProviderComponent(
            value = remember { mutableStateOf(SyncAuthProvider.Microsoft) },
            enabled = true,
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSyncProviderComponent_Yandex() {
    AppTheme {
        SyncProviderComponent(
            value = remember { mutableStateOf(SyncAuthProvider.Yandex) },
            enabled = true,
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSigninComponent() {
    AppTheme {
        SigninComponent(true) {}
    }
}

@Preview
@Composable
private fun PreviewSigninComponent_Disabled() {
    AppTheme {
        SigninComponent(false) {}
    }
}

@Preview
@Composable
private fun PreviewSignoutComponent() {
    AppTheme {
        SignoutComponent {}
    }
}
