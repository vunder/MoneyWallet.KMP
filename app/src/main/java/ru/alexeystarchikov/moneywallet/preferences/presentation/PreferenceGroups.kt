package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun PreferenceGroups(
    showNotifications: Boolean,
    showPurchase: Boolean,
    onScreenClick: (PreferenceScreen) -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
    ) {
        SettingsClickable(
            name = stringResource(id = R.string.prefs_security),
            description = stringResource(id = R.string.prefs_security_description),
            icon = { Icon(painterResource(id = R.drawable.ic_security_black_24dp), null) }
        ) {
//            onScreenClick(PreferenceScreen.Security)
        }

        SettingsClickable(
            name = stringResource(id = R.string.prefs_application),
            description = stringResource(id = R.string.prefs_app_description),
            icon = { Icon(Icons.Default.Settings, null) }
        ) {
            onScreenClick(PreferenceScreen.Application)
        }

        SettingsClickable(
            name = stringResource(id = R.string.prefs_transactions),
            description = stringResource(id = R.string.prefs_transactions_description),
            icon = { Icon(painterResource(id = R.drawable.ic_receipt_black_24dp), null) }
        ) {
            onScreenClick(PreferenceScreen.Transactions)
        }

        SettingsClickable(
            name = stringResource(id = R.string.prefs_shortcuts),
            description = stringResource(id = R.string.prefs_shortcuts_description),
            icon = { Icon(painterResource(id = R.drawable.ic_shortcut_black_24dp), null) }
        ) {
            onScreenClick(PreferenceScreen.Shortcuts)
        }

        SettingsClickable(
            name = stringResource(id = R.string.prefs_confirmations),
            description = stringResource(id = R.string.prefs_confirmations_description),
            icon = { Icon(Icons.Default.Check, null) }
        ) {
            onScreenClick(PreferenceScreen.Confirmations)
        }

        SettingsClickable(
            name = stringResource(id = R.string.prefs_database),
            description = stringResource(id = R.string.prefs_database_description),
            icon = { Icon(painterResource(id = R.drawable.ic_data_usage_black_24dp), null) }
        ) {
            onScreenClick(PreferenceScreen.Database)
        }

        SettingsClickable(
            name = stringResource(id = R.string.prefs_sync),
            icon = { Icon(painterResource(id = R.drawable.ic_sync_black_24dp), null) }
        ) {
            onScreenClick(PreferenceScreen.Synchronization)
        }

        SettingsClickable(
            name = stringResource(id = R.string.prefs_shared_data),
            description = stringResource(id = R.string.prefs_shared_data_description),
            icon = { Icon(Icons.Default.Share, null) }
        ) {
            onScreenClick(PreferenceScreen.SharedData)
        }

        if (showNotifications)
            SettingsClickable(
                name = stringResource(id = R.string.prefs_notifications),
                description = stringResource(id = R.string.prefs_notifications_description),
                icon = { Icon(Icons.Default.Notifications, null) }
            ) {
                onScreenClick(PreferenceScreen.Notifications)
            }

        SettingsClickable(
            name = stringResource(id = R.string.prefs_app_analytics),
            description = stringResource(id = R.string.prefs_app_analytics_description),
            icon = { Icon(painterResource(id = R.drawable.ic_bug_report_24dp), null) }
        ) {
            onScreenClick(PreferenceScreen.Analytics)
        }

        SettingsClickable(
            name = stringResource(id = R.string.prefs_about),
            description = BuildConfig.ShortVersion,
            icon = { Icon(Icons.Outlined.Info, null) }
        ) {
            onScreenClick(PreferenceScreen.AppAbout)
        }

        if (showPurchase)
            SettingsClickable(
                name = stringResource(id = R.string.prefs_purchase),
                description = stringResource(id = R.string.prefs_purchase_description),
                icon = { Icon(Icons.Default.ShoppingCart, null) }
            ) {
                onScreenClick(PreferenceScreen.Purchase)
            }
    }
}

@Preview
@Composable
private fun PreviewPreferenceGroups() {
    AppTheme {
        PreferenceGroups(
            showNotifications = true,
            showPurchase = true,
            onScreenClick = {}
        )
    }
}
