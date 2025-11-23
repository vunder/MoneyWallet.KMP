package ru.alexeystarchikov.moneywallet.application

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.notifications_database_check_channel_description
import moneywallet.composeapp.generated.resources.notifications_database_check_channel_name
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.DatabaseMaintenanceNotifier
import kotlin.random.Random

class AndroidDatabaseMaintenanceNotifier(
    private val applicationContext: Context
) : DatabaseMaintenanceNotifier {
    override suspend fun init() {
        val name = getString(Res.string.notifications_database_check_channel_name)
        val descriptionText = getString(Res.string.notifications_database_check_channel_description)
        val importance = NotificationManager.IMPORTANCE_HIGH
        val channel = NotificationChannel(CHANNEL_ID, name, importance)
        channel.setShowBadge(false)
        channel.description = descriptionText
        // Register the channel with the system
        val notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    override fun notifyBigText(deeplink: String, title: String, summary: String, text: String) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        )
            return

        val notificationManager = NotificationManagerCompat.from(applicationContext)
        val activityIntent = Intent(
            Intent.ACTION_VIEW,
            deeplink.toUri()
        )
        // Using different requestCode to avoid the same intent for all notifications
        // Other way - set different action for activityIntent
        // https://medium.com/@krossovochkin/android-notifications-overview-and-pitfalls-517d1118ec83
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            deeplink.hashCode(),
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = createNotificationBuilder(CHANNEL_ID)
            .setContentTitle(title)
            .setAutoCancel(true)
            .setStyle(
                Notification.BigTextStyle()
                    .setSummaryText(summary)
                    .bigText(text)
            )
            .setContentIntent(contentIntent)
        notificationManager.notify(deeplink.hashCode(), builder.build())
    }

    override fun notify(title: String, message: String) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val builder = createNotificationBuilder(CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
        val notificationManager = NotificationManagerCompat.from(applicationContext)
        notificationManager.notify(Random.nextInt(), builder.build())
    }

    private fun createNotificationBuilder(
        channelId: String,
        groupId: String = ""
    ): Notification.Builder {
        val builder = Notification.Builder(applicationContext, channelId)
        if (groupId.isNotBlank())
            builder.setGroup(groupId)

        builder
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setColor(0x1BA0E1)

        return builder
    }

    companion object {
        const val CHANNEL_ID = "database_maintenance_channel"
    }
}
