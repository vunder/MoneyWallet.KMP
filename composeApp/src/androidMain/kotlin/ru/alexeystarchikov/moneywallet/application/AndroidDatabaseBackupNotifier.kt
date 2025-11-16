package ru.alexeystarchikov.moneywallet.application

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.notifications_backup_channel_description
import moneywallet.composeapp.generated.resources.notifications_backup_channel_name
import moneywallet.composeapp.generated.resources.notifications_backup_quota_control
import moneywallet.composeapp.generated.resources.notifications_backup_signin
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.SignInHandlerActivity
import ru.alexeystarchikov.moneywallet.domain.DatabaseBackupNotifier
import java.util.Date
import kotlin.random.Random

class AndroidDatabaseBackupNotifier(
    private val applicationContext: Context
) : DatabaseBackupNotifier {
    private var notificationManager: NotificationManagerCompat? = null
    private val notificationId = Random.nextInt()

    override suspend fun init() {
        val name = getString(Res.string.notifications_backup_channel_name)
        val descriptionText = getString(Res.string.notifications_backup_channel_description)
        val importance = NotificationManager.IMPORTANCE_DEFAULT
        val channel = NotificationChannel(CHANNEL_ID, name, importance)
        channel.setShowBadge(false)
        channel.description = descriptionText
        // Register the channel with the system
        val systemNotificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        systemNotificationManager.createNotificationChannel(channel)

        notificationManager = NotificationManagerCompat.from(applicationContext)
    }

    override suspend fun update(title: String, text: String, p: Any) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        )
            return

        val builder = createNotificationBuilder()
            .setContentTitle(title)
            .setContentText(text)
            .setProgress(0, 0, true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                createNotificationAction(
                    Res.string.dialog_cancel,
                    p as PendingIntent
                )
            )
        notificationManager?.notify(notificationId, builder.build())
    }

    override suspend fun progress(title: String, text: String, progress: Int, max: Int, p: Any) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        )
            return

        val builder = createNotificationBuilder()
            .setContentTitle(title)
            .setContentText(text)
            .setProgress(max, progress, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                createNotificationAction(
                    Res.string.dialog_cancel,
                    p as PendingIntent
                )
            )
        notificationManager?.notify(notificationId, builder.build())
    }

    override fun genericError(title: String, text: String, subText: String) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            cancel()
            return
        }

        val builder = createNotificationBuilder()
            .setContentTitle(title)
            .setContentText(text)
            .apply { if (subText.isNotBlank()) setSubText(subText) }
            .setOngoing(false)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
        notificationManager?.notify(notificationId, builder.build())
    }

    override suspend fun quotaError(title: String, text: String) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        )
            return


        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            Date().time.toInt(),
            Intent(
                Intent.ACTION_VIEW,
                "https://onedrive.live.com/?ocid=PROD%5FOneDrive%2DWeb%5FSuiteNav%5FNormal%5FHeaderDiamond&v=managestorage".toUri()
            ),
            PendingIntent.FLAG_IMMUTABLE
        )

        val builder = createNotificationBuilder()
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setContentTitle(title)
            .setContentText(text)
            .setProgress(0, 0, false)
            .setOngoing(false)
            .setOnlyAlertOnce(false)
            .setAutoCancel(false)
            .setGroup("auto_backup")
            .setContentIntent(pendingIntent)
            .addAction(
                createNotificationAction(
                    Res.string.notifications_backup_quota_control,
                    pendingIntent
                )
            )
        notificationManager?.notify(notificationId, builder.build())
    }

    override suspend fun signinError(title: String, text: String) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        )
            return

        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            Date().time.toInt(),
            Intent(applicationContext, SignInHandlerActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                putExtra(SignInHandlerActivity.BACKUP_SIGN_IN, true)
                putExtra(SignInHandlerActivity.NOTIFICATION_GROUP, "auto_backup")
                putExtra(SignInHandlerActivity.NOTIFICATION_ID, notificationId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = createNotificationBuilder()
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setContentTitle(title)
            .setContentText(text)
            .setProgress(0, 0, false)
            .setOngoing(false)
            .setOnlyAlertOnce(false)
            .setAutoCancel(false)
            .setContentIntent(pendingIntent)
            .addAction(
                createNotificationAction(
                    Res.string.notifications_backup_signin,
                    pendingIntent
                )
            )
        notificationManager?.notify(notificationId, builder.build())
    }

    override fun finish(title: String, text: String, subText: String) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        )
            return

        val builder = createNotificationBuilder()
            .setContentTitle(subText)
            .setSubText(title)
            .setContentText(text)
            .setOngoing(false)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
        notificationManager?.notify(notificationId, builder.build())
    }

    override fun cancel() {
        notificationManager?.cancel(notificationId)
    }

    private fun createNotificationBuilder(): Notification.Builder {
        val builder = Notification.Builder(applicationContext, CHANNEL_ID)
        builder
            .setGroup("auto_backup")
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setColor(0x1BA0E1)

        return builder
    }

    private suspend fun createNotificationAction(
        buttonText: StringResource,
        intent: PendingIntent
    ): Notification.Action =
        Notification.Action.Builder(
            Icon.createWithResource(applicationContext, 0),
            getString(buttonText),
            intent
        ).build()

    companion object {
        const val CHANNEL_ID = "database_backup_channel"
    }
}
