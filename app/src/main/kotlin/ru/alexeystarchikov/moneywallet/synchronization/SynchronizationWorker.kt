package ru.alexeystarchikov.moneywallet.synchronization

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.work.WorkerParameters
import ru.alexeystarchikov.moneywallet.BasicCoroutineWorker
import ru.alexeystarchikov.moneywallet.R
import kotlin.random.Random

class SynchronizationWorker(context: Context, workerParams: WorkerParameters) : BasicCoroutineWorker(context, workerParams) {
    private lateinit var builder: Notification.Builder
    private lateinit var notificationManager: NotificationManagerCompat
    private val notificationId = Random.nextInt()

    override suspend fun doWork(): Result {
        notifyStatus(progress = true, success = true)
        setProgress(resultData)
        //Creating notification
        createNotificationChannel()
        @Suppress("DEPRECATION")
        builder = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(applicationContext, CHANNEL_ID) else Notification.Builder(applicationContext))
                .setSmallIcon(R.drawable.ic_stat_tile)
                .setContentTitle(getString(R.string.notifications_sync_title))
                .setProgress(0, 0, true)
        notificationManager = NotificationManagerCompat.from(applicationContext)



        notifyStatus(progress = true, success = true)
        return Result.success(resultData)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = getString(R.string.notifications_sync_channel_name)
            val descriptionText = getString(R.string.notifications_sync_channel_description)
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, name, importance)
            channel.setShowBadge(false)
            channel.description = descriptionText
            // Register the channel with the system
            val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun updateNotification(messageId: Int) {
        builder
                .setContentText(getString(messageId))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
        notificationManager.notify(notificationId, builder.build())
    }

    private fun progressNotification(progress: Int, max: Int) {
        builder
                .setProgress(max, progress, false)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
        notificationManager.notify(notificationId, builder.build())
    }

    private fun finishNotification(filename: String, size: Int) {
        builder
                .setSubText(getString(R.string.notifications_sync_done))
                .setContentText(applicationContext.getString(R.string.notifications_sync_done_status, size / (1024 * 1024).toFloat(), filename))
                .setProgress(0, 0, false)
                .setOngoing(false)
                .setOnlyAlertOnce(false)
                .setAutoCancel(true)
        notificationManager.notify(notificationId, builder.build())
    }

    private fun errorNotification(messageId: Int) {
        builder
                .setContentText(getString(messageId))
                .setProgress(0, 0, false)
                .setOngoing(false)
                .setOnlyAlertOnce(false)
                .setAutoCancel(true)
        notificationManager.notify(notificationId, builder.build())
    }

    companion object {
        const val JOB_UNIQUE_NAME = "databaseFullSync"
        private const val CHANNEL_ID = "database_full_sync_channel"
        private val TAG = SynchronizationWorker::class.java.simpleName
    }
}
