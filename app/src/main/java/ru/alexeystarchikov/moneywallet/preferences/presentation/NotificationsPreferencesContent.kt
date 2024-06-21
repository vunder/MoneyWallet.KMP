package ru.alexeystarchikov.moneywallet.preferences.presentation

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.app.NotificationManagerCompat
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionsWorker
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker

@Composable
fun NotificationsPreferencesContent(modifier: Modifier = Modifier) {
    val localContext = LocalContext.current
    val notificationsManager = NotificationManagerCompat.from(localContext)
    val notifications = remember { mutableStateOf(notificationsManager.areNotificationsEnabled()) }
    val scheduledTransaction =
        notificationsManager.getNotificationChannel(ScheduledTransactionsWorker.CHANNEL_ID)
    val databaseBackup = notificationsManager.getNotificationChannel(BackupWorker.CHANNEL_ID)
    val synchronization =
        notificationsManager.getNotificationChannel(SynchronizationWorker.CHANNEL_ID)
    val databaseCheck =
        notificationsManager.getNotificationChannel(DatabaseMaintenanceWorker.CHANNEL_ID)
    val databaseErrors =
        notificationsManager.getNotificationChannel(MoneyWalletDatabaseInternal.CHANNEL_ID)

    Column(modifier = modifier.fillMaxWidth()) {
        SettingsGroup(name = stringResource(id = R.string.prefs_notifications_help)) {}

        PrefsDivider()

        NotificationsComponent(
            value = notifications,
            onClick = {
                localContext.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", localContext.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            }
        )

        SettingsGroup(name = stringResource(id = R.string.prefs_notifications_specific)) {
            ScheduledTransactionsComponent(
                channel = scheduledTransaction
            )
            DatabaseBackupComponent(
                channel = databaseBackup
            )
            SynchronizationComponent(
                channel = synchronization
            )
            DatabaseCheckComponent(
                channel = databaseCheck
            )
            DatabaseErrorsComponent(
                channel = databaseErrors
            )
        }
    }
}

@Composable
fun NotificationsComponent(
    value: State<Boolean>,
    onClick: () -> Unit
) {
    SettingsSwitch(
        name = stringResource(id = R.string.prefs_notifications),
        description = stringResource(id = R.string.prefs_notifications_tap_to_open_settings),
        state = value,
        onClick = onClick
    )
}

@Composable
fun ScheduledTransactionsComponent(
    channel: NotificationChannel?
) {
    SettingsSwitch(
        name = stringResource(id = R.string.notifications_schedule_execution_channel_name),
        description = if (channel == null) stringResource(id = R.string.prefs_notifications_specific_never_show) else null,
        state = remember { mutableStateOf(channel != null) },
        enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && channel != null && channel.importance > NotificationManager.IMPORTANCE_NONE,
        onClick = { }
    )
}

@Composable
fun DatabaseBackupComponent(
    channel: NotificationChannel?
) {
    SettingsSwitch(
        name = stringResource(id = R.string.notifications_backup_channel_name),
        description = if (channel == null) stringResource(id = R.string.prefs_notifications_specific_never_show) else null,
        state = remember { mutableStateOf(channel != null) },
        enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && channel != null && channel.importance > NotificationManager.IMPORTANCE_NONE,
        onClick = { }
    )
}

@Composable
fun SynchronizationComponent(
    channel: NotificationChannel?
) {
    SettingsSwitch(
        name = stringResource(id = R.string.notifications_sync_channel_name),
        description = if (channel == null) stringResource(id = R.string.prefs_notifications_specific_never_show) else null,
        state = remember { mutableStateOf(channel != null) },
        enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && channel != null && channel.importance > NotificationManager.IMPORTANCE_NONE,
        onClick = { }
    )
}

@Composable
fun DatabaseCheckComponent(
    channel: NotificationChannel?
) {
    SettingsSwitch(
        name = stringResource(id = R.string.notifications_database_check_channel_name),
        description = if (channel == null) stringResource(id = R.string.prefs_notifications_specific_never_show) else null,
        state = remember { mutableStateOf(channel != null) },
        enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && channel != null && channel.importance > NotificationManager.IMPORTANCE_NONE,
        onClick = { }
    )
}

@Composable
fun DatabaseErrorsComponent(
    channel: NotificationChannel?
) {
    SettingsSwitch(
        name = stringResource(id = R.string.notifications_db_error_channel_name),
        description = if (channel == null) stringResource(id = R.string.prefs_notifications_specific_never_show) else null,
        state = remember { mutableStateOf(channel != null) },
        enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && channel != null && channel.importance > NotificationManager.IMPORTANCE_NONE,
        onClick = { }
    )
}

@Preview
@Composable
private fun PreviewNotificationsComponent() {
    AppTheme {
        NotificationsComponent(
            value = remember { mutableStateOf(true) },
            onClick = {}
        )
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Preview
@Composable
private fun PreviewScheduledTransactionsComponent() {
    AppTheme {
        ScheduledTransactionsComponent(
            channel = NotificationChannel("", "", NotificationManager.IMPORTANCE_NONE)
        )
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Preview
@Composable
private fun PreviewDatabaseBackupComponent() {
    AppTheme {
        DatabaseBackupComponent(
            channel = NotificationChannel("", "", NotificationManager.IMPORTANCE_NONE)
        )
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Preview
@Composable
private fun PreviewSynchronizationComponent() {
    AppTheme {
        SynchronizationComponent(
            channel = NotificationChannel("", "", NotificationManager.IMPORTANCE_NONE)
        )
    }
}

@Preview
@Composable
private fun PreviewDatabaseCheckComponent() {
    AppTheme {
        DatabaseCheckComponent(
            channel = null
        )
    }
}

@Preview
@Composable
private fun PreviewDatabaseErrorsComponent() {
    AppTheme {
        DatabaseErrorsComponent(
            channel = null
        )
    }
}
