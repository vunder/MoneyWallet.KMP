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
import androidx.core.app.TaskStackBuilder
import androidx.core.net.toUri
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.ScheduledTransactionsNotifier
import kotlin.random.Random
import kotlin.uuid.Uuid

class AndroidScheduledTransactionsNotifier(
    private val applicationContext: Context
) : ScheduledTransactionsNotifier {
    private val notificationId = Random.nextInt()

    override fun init() {
        val name =
            applicationContext.getString(R.string.notifications_schedule_execution_channel_name)
        val descriptionText =
            applicationContext.getString(R.string.notifications_schedule_execution_channel_description)
        val importance = NotificationManager.IMPORTANCE_DEFAULT
        val channel = NotificationChannel(CHANNEL_ID, name, importance)
        channel.setShowBadge(false)
        channel.description = descriptionText
        // Register the channel with the system
        val notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    override fun notifyAutoExecutedTransaction(
        id: Uuid,
        deeplinkUrl: String,
        title: String,
        message: String
    ) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        )
            return

        val activityIntent = Intent(
            Intent.ACTION_VIEW,
            deeplinkUrl.toUri()
        )
        // Using different requestCode to avoid the same intent for all notifications
        // Other way - set different action for activityIntent
        // https://medium.com/@krossovochkin/android-notifications-overview-and-pitfalls-517d1118ec83
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            id.hashCode(),
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = createNotificationBuilder(CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setContentTitle(title)
            .setAutoCancel(true)
            .setContentText(message)
            .setContentIntent(contentIntent)
        NotificationManagerCompat.from(applicationContext)
            .notify(id.hashCode(), builder.build())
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

    override fun notifyAutoExecutedInterestTransaction(
        id: Uuid,
        deeplinkUrl: String,
        title: String,
        message: String
    ) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        )
            return

        val activityIntent = Intent(
            Intent.ACTION_VIEW,
            deeplinkUrl.toUri()
        )
        // Using different requestCode to avoid the same intent for all notifications
        // Other way - set different action for activityIntent
        // https://medium.com/@krossovochkin/android-notifications-overview-and-pitfalls-517d1118ec83
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            id.hashCode(),
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = createNotificationBuilder(CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setContentTitle(title)
            .setAutoCancel(true)
            .setContentText(message)
            .setContentIntent(contentIntent)
        NotificationManagerCompat.from(applicationContext)
            .notify(id.hashCode(), builder.build())
    }

    override fun notifySchedule(
        deeplinkUrl: String,
        title: String,
        message: String,
        subMessage: String
    ) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        )
            return

        // Create an Intent for the activity you want to start
        val resultIntent = Intent(Intent.ACTION_VIEW).apply {
            setData(deeplinkUrl.toUri())
            setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        // Create the TaskStackBuilder and add the intent, which inflates the back stack
        val stackBuilder = TaskStackBuilder.create(applicationContext)
        stackBuilder.addNextIntentWithParentStack(resultIntent)
        // Get the PendingIntent containing the entire back stack
        val resultPendingIntent =
            stackBuilder.getPendingIntent(
                0,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

        val builder = createNotificationBuilder(CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setContentTitle(title)
            .setAutoCancel(true)
            .setContentText(message)
            .setSubText(subMessage)
            .setContentIntent(resultPendingIntent)
            .setStyle(
                Notification.BigTextStyle()
                    .bigText(message)
            )
        NotificationManagerCompat.from(applicationContext)
            .notify(notificationId, builder.build())
    }

    companion object {
        private const val CHANNEL_ID = "schedule_execution_channel"
    }
}
