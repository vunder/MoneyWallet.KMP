package ru.alexeystarchikov.moneywallet.preferences

import android.app.NotificationManager
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.core.app.NotificationManagerCompat
import androidx.preference.SwitchPreference
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionsWorker
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker

class NotificationsPreferenceFragment : PreferenceFragmentBase() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences_notifications, rootKey)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val notificationsManager = NotificationManagerCompat.from(requireContext())
        findPreference<SwitchPreference>("notifications_enabled")?.isChecked =
            notificationsManager.areNotificationsEnabled()

        setChannelNotificationsPreferences(
            notificationsManager,
            ScheduledTransactionsWorker.CHANNEL_ID,
            "notifications_scheduled_transactions"
        )
        setChannelNotificationsPreferences(
            notificationsManager,
            BackupWorker.CHANNEL_ID,
            "notifications_backup"
        )
        setChannelNotificationsPreferences(
            notificationsManager,
            SynchronizationWorker.CHANNEL_ID,
            "notifications_sync"
        )
        setChannelNotificationsPreferences(
            notificationsManager,
            DatabaseMaintenanceWorker.CHANNEL_ID,
            "notifications_database_maintenance"
        )
        setChannelNotificationsPreferences(
            notificationsManager,
            MoneyWalletDatabaseInternal.CHANNEL_ID,
            "notifications_db_error"
        )
    }

    private fun setChannelNotificationsPreferences(
        notificationsManager: NotificationManagerCompat,
        channelId: String,
        preferenceName: String
    ) {
        val channel = notificationsManager.getNotificationChannel(channelId)
        findPreference<SwitchPreference>(preferenceName)?.let { preference ->
//            preference.isVisible = true
            preference.isEnabled = channel != null
            preference.summary =
                if (channel == null) getString(R.string.prefs_notifications_specific_never_show) else null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && channel != null) {
                preference.isChecked = channel.importance > NotificationManager.IMPORTANCE_NONE
            }
        }
    }
}
