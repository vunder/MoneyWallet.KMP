package ru.alexeystarchikov.moneywallet.preferences

import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.preference.Preference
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

    override fun onResume() {
        super.onResume()

        val notificationsManager = NotificationManagerCompat.from(requireContext())
        findPreference<SwitchPreference>("notifications_enabled")?.let { preference ->
            preference.isChecked = notificationsManager.areNotificationsEnabled()
            preference.isSelectable = !preference.isChecked
        }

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

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        if (preference.key == "notifications_enabled" && !(preference as SwitchPreference).isChecked) {
            preference.isChecked = false
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", requireActivity().packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            return true
        }

        return super.onPreferenceTreeClick(preference)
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
