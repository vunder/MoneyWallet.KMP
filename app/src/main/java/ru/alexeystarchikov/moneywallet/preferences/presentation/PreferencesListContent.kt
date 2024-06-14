package ru.alexeystarchikov.moneywallet.preferences.presentation

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.worklog.Status
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncStatus
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.util.Calendar
import java.util.Locale

@Composable
fun PreferencesListContent(
    syncStatus: SyncStatus?,
    extendedPreferences: Boolean,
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
            icon = { Icon(Icons.Default.Security, null) }
        ) {
            onScreenClick(PreferenceScreen.Security)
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
            icon = { Icon(Icons.Default.Receipt, null) }
        ) {
            onScreenClick(PreferenceScreen.Transactions)
        }

        SettingsClickable(
            name = stringResource(id = R.string.prefs_shortcuts),
            description = stringResource(id = R.string.prefs_shortcuts_description),
            icon = { Icon(Icons.Default.Link, null) }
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
            icon = { Icon(Icons.Default.DataUsage, null) }
        ) {
            onScreenClick(PreferenceScreen.Database)
        }

        val syncSummary = if (syncStatus != null) {
            buildString(500) {
                appendLine(
                    stringResource(
                        id = R.string.prefs_sync_summary_time,
                        DateUtils.getRelativeTimeSpanString(
                            syncStatus.startTime.time,
                            Calendar.getInstance(Locale.getDefault()).time.time,
                            DateUtils.MINUTE_IN_MILLIS,
                            DateUtils.FORMAT_ABBREV_ALL
                        )
                    ),
                )
                if (syncStatus.totalChanges > 0) {
                    appendLine(
                        stringResource(
                            id = R.string.prefs_sync_summary_changes,
                            syncStatus.totalChanges
                        )
                    )
                } else if (syncStatus.status == Status.Failure) {
                    appendLine(stringResource(id = R.string.prefs_sync_summary_error))
                }
            }.trim()
        } else {
            null
        }
        SettingsClickable(
            name = stringResource(id = R.string.prefs_sync),
            description = syncSummary,
            icon = { Icon(Icons.Default.Sync, null) }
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

        if (extendedPreferences)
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
            icon = { Icon(Icons.Default.BugReport, null) }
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

        if (extendedPreferences && showPurchase)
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
private fun PreviewPreferencesListContent() {
    AppTheme {
        PreferencesListContent(
            syncStatus = null,
            extendedPreferences = true,
            showPurchase = true,
            onScreenClick = {}
        )
    }
}
