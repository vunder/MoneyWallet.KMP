package ru.alexeystarchikov.moneywallet.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.work.*
import com.mimetis.dotmim.sync.SyncAgent
import com.mimetis.dotmim.sync.SyncOptions
import com.mimetis.dotmim.sync.enumerations.SyncProvision
import com.mimetis.dotmim.sync.setup.SetupColumns
import com.mimetis.dotmim.sync.setup.SetupTable
import com.mimetis.dotmim.sync.setup.SyncSetup
import com.mimetis.dotmim.sync.sqlite.SqliteSyncProvider
import com.mimetis.dotmim.sync.web.client.WebClientOrchestrator
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.BasicCoroutineWorker
import ru.alexeystarchikov.moneywallet.Encryption.encrypt
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.SyncHandlerActivity
import ru.alexeystarchikov.moneywallet.cloud.OneDriveApiWrapper
import ru.alexeystarchikov.moneywallet.cloud.UnauthorizedException
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.migrations.getTablesInfo
import ru.alexeystarchikov.moneywallet.dao.migrations.tableColumns
import ru.alexeystarchikov.moneywallet.domain.WorkerStorageRepository
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Named
import kotlin.math.min
import kotlin.random.Random

class BackupWorker(
    context: Context,
    workerParams: WorkerParameters
) : BasicCoroutineWorker(context, workerParams) {
    private var builder: Notification.Builder? = null
    private var notificationManager: NotificationManagerCompat? = null
    private val notificationId = Random.nextInt()

    @Inject
    @Named("OneDrive")
    lateinit var authenticator: MSALWrapper

    @Inject
    lateinit var storage: WorkerStorageRepository

    override suspend fun doWork(): Result {
        (applicationContext as? App)?.appComponent?.inject(this)

        notifyStatus(storage, progress = true, success = true)
        setProgress(resultData)
        //Creating notification
        createNotificationChannel()
        builder = createNotificationBuilder(CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setContentTitle(getString(R.string.notifications_backup_title))
            .setProgress(0, 0, true)
        notificationManager = NotificationManagerCompat.from(applicationContext)
        updateNotification(R.string.notifications_backup_preparing)

        try {
            var authHeader = inputData.getString(AUTH_HEADER)
            if (authHeader.isNullOrBlank()) {
                if (!initOneDrive()) {
                    signInErrorNotification(R.string.notifications_backup_error_sign_in_error)
                    notifyStatus(storage, progress = false, success = false)
                    return Result.failure(resultData)
                } else {
                    authHeader = authenticator.authHeader
                }
            }
            val wrapper = OneDriveApiWrapper(authHeader)

            setProgress(resultDataBuilder.putInt(PROGRESS, 0).build())

            //Uploading file
            updateNotification(R.string.notifications_backup_sending_file)
            val sdf = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.getDefault())

            val timestamp = sdf.format(Calendar.getInstance(Locale.getDefault()).time)
            var filename = if (tags.contains(PERIODIC_JOB_UNIQUE_NAME))
                "$timestamp-auto.sqlite"
            else
                "$timestamp.sqlite"

            val sourceFilename = inputData.getString(FILENAME)
            val bytes = if (sourceFilename.isNullOrBlank()) {
                prepareDatabaseBackup()
            } else {
                val file = File(sourceFilename)
                filename = file.name
                file.readBytes()
            }
            if (bytes == null) {
                errorNotification(R.string.notifications_backup_error_database_prepare)
                return Result.failure(resultData)
            }

            //Creating upload session
            val uploadSession = try {
                wrapper.createUploadSession("/MoneyWallet/Backup", filename)
            } catch (e: Throwable) {
                errorNotification(R.string.notifications_backup_error_session_request_error)
                if (e !is UnknownHostException && e !is SocketTimeoutException) {
                    CrashesHelper.logError(e, "Create session exception")
                }
                notifyStatus(storage, progress = false, success = false)
                return Result.retry()
            }
            //Uploading data by SESSION_PART_SIZE
            var position = 0
            var sendErrorCount = 0
            while (position < bytes.size) {
                val length = min(SESSION_PART_SIZE, bytes.size - position)
                val uploadProgress = try {
                    wrapper.uploadBytesToSession(
                        uploadSession.uploadUrl,
                        bytes,
                        position,
                        length
                    )
                } catch (e: SocketTimeoutException) {
                    ++sendErrorCount
                    return if (sendErrorCount >= 4) {
                        errorNotification(R.string.notifications_backup_error_send_part_request_error)
                        val properties = mutableMapOf(
                            "Source" to "Send part timeout exception",
                            "bytesTransferred" to e.bytesTransferred.toString()
                        )
                        CrashesHelper.logError(e, properties, null)
                        notifyStatus(storage, progress = false, success = false)
                        wrapper.cancelUploadSession(uploadSession.uploadUrl)
                        Result.retry()
                    } else {
                        continue
                    }
                } catch (e: Throwable) {
                    ++sendErrorCount
                    return if (sendErrorCount >= 4) {
                        errorNotification(R.string.notifications_backup_error_send_part_request_error)
                        wrapper.cancelUploadSession(uploadSession.uploadUrl)
                        if (e !is UnknownHostException && e !is ConnectException) {
                            val properties = hashMapOf("Source" to "Send part io exception")
                            CrashesHelper.logError(e, properties)
                        }
                        notifyStatus(storage, progress = false, success = false)
                        Result.retry()
                    } else {
                        continue
                    }
                }
                if (uploadProgress.nextExpectedRanges.isEmpty()) {
                    position += SESSION_PART_SIZE
                } else {
                    val chunks = uploadProgress.nextExpectedRanges[0].split("-".toRegex()).map {
                        it.toIntOrNull() ?: -1
                    }
                    position = chunks[0]
                }
                progressNotification(position, bytes.size)
                setProgress(
                    resultDataBuilder
                        .putInt(PROGRESS, min((position * 100.0 / bytes.size).toInt(), 100))
                        .build()
                )
            }
            finishNotification(filename, bytes.size)
            setProgress(resultDataBuilder.putInt(PROGRESS, 100).build())
            notifyStatus(storage, progress = false, success = true)
            return Result.success(resultData)
        } catch (exception: Throwable) {
            when (exception) {
                is UnauthorizedException -> {
                    signInErrorNotification(R.string.notifications_backup_error_need_to_sign_in)
                    notifyStatus(storage, progress = false, success = false)
                    return Result.failure(resultData)
                }
                !is CancellationException -> {
                    CrashesHelper.logError(exception, "BackupWorker.exception")
                    builder!!
                        .setContentText("Unknown error: ${exception.message}")
                        .setProgress(0, 0, false)
                        .setOngoing(false)
                        .setOnlyAlertOnce(false)
                        .setAutoCancel(true)
                    notificationManager!!.notify(notificationId, builder!!.build())
                }
                else -> {
                    builder!!
                        .setProgress(0, 0, false)
                        .setOngoing(false)
                        .setOnlyAlertOnce(false)
                        .setAutoCancel(true)
                    notificationManager!!.notify(notificationId, builder!!.build())
                }
            }
            notifyStatus(storage, progress = false, success = true)
            return Result.failure(resultData)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = getString(R.string.notifications_backup_channel_name)
            val descriptionText = getString(R.string.notifications_backup_channel_description)
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, name, importance)
            channel.setShowBadge(false)
            channel.description = descriptionText
            // Register the channel with the system
            val notificationManager =
                applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun prepareDatabaseBackup(): ByteArray? {
        val database = MoneyWalletDatabase.createInstance(applicationContext)
        PreferencesHelper.backupValues(applicationContext, database.optionDao)
        database.openHelper.writableDatabase.execSQL("VACUUM;")
        database.close()

        val outfile = File.createTempFile("dbBackup", ".sqlite", applicationContext.cacheDir)
        applicationContext.getDatabasePath("moneywallet.sqlite").copyTo(outfile, overwrite = true)

        try {
            DatabaseHelper.DbHelper(applicationContext, outfile.path, null, DB_VERSION)
                .use { helper ->
                    val syncSetup = SyncSetup()
                    fillSyncSetup(helper, syncSetup)
                    val serverOrchestrator = WebClientOrchestrator("")
                    SqliteSyncProvider(applicationContext, helper).use { clientProvider ->
                        val syncOptions = SyncOptions(useVerboseErrors = true)
                        val agent =
                            SyncAgent(clientProvider, serverOrchestrator, syncOptions, syncSetup)
                        agent.localOrchestrator.deprovision(
                            EnumSet.of(
                                SyncProvision.TrackingTable,
                                SyncProvision.StoredProcedures,
                                SyncProvision.Triggers,
                                SyncProvision.ClientScope
                            )
                        )
                    }
                }
        } catch (e: Exception) {
            CrashesHelper.logError(e, "BackupWorker.prepareDatabaseBackup.deprovision")
            outfile.delete()
            File(outfile.path + "-journal").delete()
            return null
        }

        val `is`: InputStream
        var data: ByteArray? = null
        try {
            `is` =
                FileInputStream(outfile)//applicationContext.getDatabasePath("moneywallet.sqlite"))
            data = encrypt(`is`)
            `is`.close()
            outfile.delete()
            File(outfile.path + "-journal").delete()
        } catch (e: Exception) {
            CrashesHelper.logError(e, "BackupWorker.prepareDatabaseBackup")
        }
        return data
    }

    private fun fillSyncSetup(helper: DatabaseHelper.DbHelper, syncSetup: SyncSetup) {
        helper.readableDatabase.use { db ->
            db.getTablesInfo()
                .filter { tableInfo ->
                    val columns = db.tableColumns(tableInfo.tableName)
                    columns.any { it.isPk && it.type == "TEXT" }
                }
                .map { tableInfo -> tableInfo.tableName }
                .forEach { tableName ->
                    syncSetup.tables.add(SetupTable(
                        tableName,
                        "",
                        SetupColumns().apply {
                            addAll(db.tableColumns(tableName).map { it.name })
                        }
                    ))
                }
        }
    }

    private fun updateNotification(messageId: Int) {
        builder!!
            .setContentText(getString(messageId))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
        notificationManager!!.notify(notificationId, builder!!.build())
    }

    private fun progressNotification(progress: Int, max: Int) {
        builder!!
            .setProgress(max, progress, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
        notificationManager!!.notify(notificationId, builder!!.build())
    }

    private fun finishNotification(filename: String, size: Int) {
        builder!!
            .setSubText(getString(R.string.notifications_backup_done))
            .setContentText(
                applicationContext.getString(
                    R.string.notifications_backup_done_status,
                    size / (1024 * 1024).toFloat(),
                    filename
                )
            )
            .setProgress(0, 0, false)
            .setOngoing(false)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
        notificationManager!!.notify(notificationId, builder!!.build())
    }

    private fun errorNotification(messageId: Int) {
        builder!!
            .setContentText(getString(messageId))
            .setProgress(0, 0, false)
            .setOngoing(false)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
        notificationManager!!.notify(notificationId, builder!!.build())
    }

    private fun signInErrorNotification(messageId: Int) {
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            Date().time.toInt(),
            Intent(applicationContext, SyncHandlerActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                putExtra(SyncHandlerActivity.SHARED_DATA_SIGN_IN, true)
                putExtra(SyncHandlerActivity.ACTION_AFTER, SyncHandlerActivity.BACKUP)
                putExtra(SyncHandlerActivity.NOTIFICATION_GROUP, "sign-in-error")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        )

        builder = createNotificationBuilder(CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setContentTitle(getString(R.string.notifications_backup_title))
            .setContentText(getString(messageId))
            .setProgress(0, 0, false)
            .setOngoing(false)
            .setOnlyAlertOnce(false)
            .setAutoCancel(false)
            .setGroup("sign-in-error")
            .setContentIntent(pendingIntent)
            .addAction(
                createNotificationAction(
                    0,
                    R.string.notifications_backup_signin,
                    pendingIntent
                )
            )
        notificationManager!!.notify(notificationId, builder!!.build())
    }

    private suspend fun initOneDrive(): Boolean {
        val channel = Channel<Boolean>()
        authenticator.initialize(applicationContext)
        CoroutineScope(Dispatchers.IO + Job()).launch {
            authenticator.state
                .filter { it.isDeterministic() }
                .map { it == AuthState.SignedIn }
                .take(1)
                .catch {
                    channel.send(false)
                }
                .collect { channel.send(it) }
        }

        return channel.receive()
    }

    companion object {
        private const val PERIODIC_JOB_UNIQUE_NAME = "periodic_autoBackup"
        private const val JOB_UNIQUE_NAME = "autoBackup"
        private const val ANY_JOB_UNIQUE_NAME = "any_backup_task"
        const val PROGRESS = "progress"
        private const val CHANNEL_ID = "database_backup_channel"
        private const val SESSION_PART_SIZE = 327680
        private const val AUTH_HEADER = "AuthHeader"
        private const val FILENAME = "Filename"

        fun launchOnce(context: Context, authHeader: String = "") {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val syncRequest = OneTimeWorkRequest.Builder(BackupWorker::class.java)
                .setConstraints(constraints)
                .addTag(JOB_UNIQUE_NAME)
                .setInputData(
                    Data.Builder()
                        .putString(AUTH_HEADER, authHeader)
                        .build()
                )
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(
                    JOB_UNIQUE_NAME,
                    ExistingWorkPolicy.APPEND_OR_REPLACE,
                    syncRequest
                )
        }

        fun launchOnce(context: Context, filename: String, authHeader: String = "") {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val syncRequest = OneTimeWorkRequest.Builder(BackupWorker::class.java)
                .setConstraints(constraints)
                .addTag(JOB_UNIQUE_NAME)
                .addTag(ANY_JOB_UNIQUE_NAME)
                .setInputData(
                    Data.Builder()
                        .putString(AUTH_HEADER, authHeader)
                        .putString(FILENAME, filename)
                        .build()
                )
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(
                    JOB_UNIQUE_NAME + filename,
                    ExistingWorkPolicy.APPEND_OR_REPLACE,
                    syncRequest
                )
        }

        fun launchPeriodically(context: Context, daysPeriod: Int) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val backupWorkRequest: PeriodicWorkRequest =
                PeriodicWorkRequest.Builder(
                    BackupWorker::class.java,
                    daysPeriod.toLong(),
                    TimeUnit.DAYS
                )
                    .setConstraints(constraints)
                    .setInitialDelay(
                        PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS,
                        TimeUnit.MILLISECONDS
                    )
                    .setBackoffCriteria(
                        BackoffPolicy.EXPONENTIAL,
                        PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS,
                        TimeUnit.MILLISECONDS
                    )
                    .addTag(PERIODIC_JOB_UNIQUE_NAME)
                    .addTag(ANY_JOB_UNIQUE_NAME)
                    .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    PERIODIC_JOB_UNIQUE_NAME,
                    ExistingPeriodicWorkPolicy.REPLACE,
                    backupWorkRequest
                )
        }

        fun getAllWorkInfos(context: Context): List<WorkInfo> =
            WorkManager.getInstance(context).getWorkInfosByTag(ANY_JOB_UNIQUE_NAME).get()

        fun cancelPeriodically(context: Context) =
            WorkManager.getInstance(context).cancelAllWorkByTag(PERIODIC_JOB_UNIQUE_NAME)

        fun cancelAllSingle(context: Context) =
            WorkManager.getInstance(context).cancelAllWorkByTag(JOB_UNIQUE_NAME)
    }
}
