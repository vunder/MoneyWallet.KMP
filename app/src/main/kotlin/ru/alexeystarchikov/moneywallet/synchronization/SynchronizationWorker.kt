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
import ru.alexeystarchikov.moneywallet.dotmim.sync.Progress
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncAgent
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncOptions
import ru.alexeystarchikov.moneywallet.dotmim.sync.args.ProgressArgs
import ru.alexeystarchikov.moneywallet.dotmim.sync.serialization.Converter
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncRow
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup
import ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite.SqliteSyncProvider
import ru.alexeystarchikov.moneywallet.dotmim.sync.web.client.WebClientOrchestrator
import ru.alexeystarchikov.moneywallet.synchronization.data.service.DotmimServiceImpl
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

        val userId = this.inputData.getString("UserId")

        val serverOrchestrator = WebClientOrchestrator(DotmimServiceImpl(), object : Converter {
            override val key: String
                get() = "UserId"

            override fun beforeSerialize(row: SyncRow) {
                row["UserId"] = userId
            }

            override fun afterDeserialized(row: SyncRow) {
                row["UserId"] = null
            }
        })
        val clientProvider = SqliteSyncProvider(applicationContext, "moneywallet", 10)
        val syncSetup = SyncSetup()
        val syncOptions = SyncOptions(useVerboseErrors = true)
        val agent = SyncAgent(clientProvider, serverOrchestrator, syncOptions, syncSetup)
        val scope = agent.localOrchestrator.getClientScope()

        val progress = object : Progress<ProgressArgs> {
            override fun report(value: ProgressArgs) {
                progressNotification((value.progressPercentage * 100).toInt())
            }
        }

        var s1 = agent.synchronize(progress = progress)
        if (scope.isNewScope) {
            // Get local schema
            val schema = agent.localOrchestrator.getSchema(progress)
            // Resetting primary keys to force to use SyncId as primary key
            for (t in schema.tables) {
                t.primaryKeys.clear()
                t.primaryKeys.add("SyncId")
            }
            // Update all rows on the client side that does not have any tracking rows
            agent.localOrchestrator.updateUntrackedRows(schema, progress)
            s1 = agent.synchronize(progress = progress)
        }

        finishNotification(s1.toString())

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

    private fun progressNotification(progress: Int) {
        builder
                .setProgress(100, progress, false)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
        notificationManager.notify(notificationId, builder.build())
    }

    private fun finishNotification(status: String) {
        builder
                .setSubText(getString(R.string.notifications_sync_done))
                .setContentText(status)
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
