package ru.alexeystarchikov.moneywallet.preferences.shared_data.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun CloudProviderComponent(
    enabled: Boolean,
    signedIn: Boolean,
    noSubscribers: Boolean,
    featureDisabled: Boolean,
    onClick: () -> Unit
) {
    SettingsClickable(
        name = if (signedIn)
            stringResource(id = R.string.prefs_shared_data_cloud_provider) + " (OneDrive)"
        else
            stringResource(id = R.string.prefs_shared_data_cloud_provider),
        description = when {
            !signedIn -> stringResource(id = R.string.prefs_shared_data_messages_not_signed_in)
            noSubscribers -> stringResource(id = R.string.prefs_shared_data_messages_no_subscribers)
            featureDisabled -> stringResource(id = R.string.prefs_shared_data_messages_sync_disabled)
            else -> null
        },
        enabled = enabled,
        onClick = onClick
    )
}


@Preview
@Composable
private fun PreviewNotSigned() {
    AppTheme {
        CloudProviderComponent(
            enabled = true,
            signedIn = false,
            noSubscribers = false,
            featureDisabled = false,
            onClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSignedNoSubscribers() {
    AppTheme {
        CloudProviderComponent(
            enabled = true,
            signedIn = true,
            noSubscribers = true,
            featureDisabled = false,
            onClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSignedDisabled() {
    AppTheme {
        CloudProviderComponent(
            enabled = true,
            signedIn = true,
            noSubscribers = false,
            featureDisabled = true,
            onClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSignedReady() {
    AppTheme {
        CloudProviderComponent(
            enabled = true,
            signedIn = true,
            noSubscribers = false,
            featureDisabled = false,
            onClick = {}
        )
    }
}
