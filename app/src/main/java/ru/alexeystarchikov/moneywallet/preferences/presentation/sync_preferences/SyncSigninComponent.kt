package ru.alexeystarchikov.moneywallet.preferences.presentation.sync_preferences

import android.app.Activity
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSelector
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider

@Composable
fun SyncSigninComponent(viewModel: SynchronizationPreferencesViewModel) {
    val signedIn by viewModel.signedInFlow.collectAsState(initial = false)
    val authProvider = viewModel.authProvider.collectAsState()

    SyncProviderComponent(
        value = authProvider,
        enabled = !signedIn,
        onChange = { viewModel.setAuthProvider(it) }
    )

    if (!signedIn) {
        val localContext = LocalContext.current
        SigninComponent {
            viewModel.signIn(localContext as Activity)
        }
    } else {
        val coroutineScope = rememberCoroutineScope()
        val localContext = LocalContext.current
        SignoutComponent {
            coroutineScope.launch {
                viewModel.signOut(localContext)
            }
        }
    }
}

@Composable
fun SyncProviderComponent(
    value: State<AuthProvider>,
    enabled: Boolean,
    onChange: (AuthProvider) -> Unit
) {
    val providerValues = AuthProvider.entries.associateWith { it.name }.toPersistentMap()
    SettingsSelector(
        name = stringResource(id = R.string.prefs_sync_provider),
        enabled = enabled,
        state = value,
        items = providerValues,
        onSave = onChange
    )

}

@Composable
fun SigninComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_sync_sign_in),
        icon = { Icon(painterResource(id = R.drawable.ic_baseline_login_black_24), null) },
        onClick = onClick
    )
}

@Composable
fun SignoutComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(id = R.string.prefs_sync_sign_out),
        icon = { Icon(painterResource(id = R.drawable.ic_baseline_logout_black_24), null) },
        onClick = onClick
    )
}

@Preview
@Composable
private fun PreviewSyncProviderComponent_Microsoft() {
    AppTheme {
        SyncProviderComponent(
            value = remember { mutableStateOf(AuthProvider.Microsoft) },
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
            value = remember { mutableStateOf(AuthProvider.Yandex) },
            enabled = true,
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSigninComponent() {
    AppTheme {
        SigninComponent {}
    }
}

@Preview
@Composable
private fun PreviewSignoutComponent() {
    AppTheme {
        SignoutComponent {}
    }
}
