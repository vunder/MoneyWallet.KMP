package ru.alexeystarchikov.moneywallet.services

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorker
import androidx.work.*
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.BasicCoroutineWorker
import ru.alexeystarchikov.moneywallet.Encryption.encrypt
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.SignInHandlerActivity
import ru.alexeystarchikov.moneywallet.cloud.OneDriveApiWrapper
import ru.alexeystarchikov.moneywallet.cloud.UnauthorizedException
import ru.alexeystarchikov.moneywallet.core.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.models.worklog.LaunchType
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import javax.inject.Named
import kotlin.math.min
import kotlin.random.Random

@HiltWorker
class BackupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    @Named("OneDrive") private val authenticator: AuthLayerWrapper,
    wdb: WorkDatabase,
    private val database: MoneyWalletDatabase
) : BasicCoroutineWorker(context, workerParams, wdb) {
    private var notificationManager: NotificationManagerCompat? = null
    private val notificationId = Random.nextInt()

    override fun getLaunchType(): LaunchType {
        return if (tags.contains(JOB_UNIQUE_NAME))
            LaunchType.Manual
        else if (tags.contains(PERIODIC_JOB_UNIQUE_NAME))
            LaunchType.Periodical
        else
            LaunchType.Unknown
    }

    override suspend fun processWork(wdb: WorkDatabase, work: Work): Result {
        if (database.openHelper.readableDatabase.inTransaction())
            return Result.retry()

        setProgress(resultData)
        //Creating notification
        createNotificationChannel()
        notificationManager = NotificationManagerCompat.from(applicationContext)
        updateNotification(R.string.notifications_backup_preparing)

        var authHeader = inputData.getString(AUTH_HEADER)
        if (authHeader.isNullOrBlank()) {
            if (!initOneDrive()) {
                signInErrorNotification(R.string.notifications_backup_error_sign_in_error)
                finishWithError(wdb, work, "authHeader", "OneDrive sign-in error")
                return Result.failure(resultData)
            } else {
                authHeader = authenticator.authHeader
            }
        }
        val wrapper = OneDriveApiWrapper(authHeader)
        var uploadUrl = ""
        var needDeleteFile = false
        var file: File? = null

        try {
            setProgress(resultDataBuilder.putInt(PROGRESS, 0).build())

            val sdf = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.getDefault())
            val timestamp = sdf.format(Calendar.getInstance(Locale.getDefault()).time)

            // Preparing backup: get copy of the file, disable sync, shrink db, encrypt result
            val sourceFilename = inputData.getString(FILENAME)
            file = if (sourceFilename.isNullOrBlank()) {
                needDeleteFile = true
                val encryptedBackup =
                    File.createTempFile("dbBackup", ".sqlite", applicationContext.cacheDir)
                if (!prepareDatabaseBackup(encryptedBackup)) {
                    errorNotification(R.string.notifications_backup_error_database_prepare)
                    encryptedBackup.delete()
                    finishWithError(
                        wdb,
                        work,
                        "prepareBackup",
                        "Error while preparing database  backup"
                    )
                    return Result.failure(resultData)
                }
                encryptedBackup
            } else {
                File(sourceFilename)
            }

            // Checking available space
            val fileLength = file!!.length().toInt()
            val quotaInfo = wrapper.getQuota()
            if (quotaInfo.remaining < fileLength) {
                if (needDeleteFile) {
                    file.delete()
                }
                quotaReachedErrorNotification(fileLength, quotaInfo.remaining)
                finishWithError(wdb, work, "quotaInfo", "Quota limit reached")
                return Result.failure(resultData)
            }

            //Uploading file
            updateNotification(R.string.notifications_backup_sending_file)
            val filename = if (tags.contains(PERIODIC_JOB_UNIQUE_NAME))
                "$timestamp-auto.sqlite"
            else
                "$timestamp.sqlite"

            //Creating upload session
            val uploadSession = try {
                wrapper.createUploadSession("/MoneyWallet/Backup", filename)
            } catch (e: Throwable) {
                if (needDeleteFile)
                    file.delete()
                if (e is CancellationException)
                    notificationManager?.cancel(notificationId)
                else
                    errorNotification(R.string.notifications_backup_error_session_request_error)
                if (e !is UnknownHostException && e !is SocketTimeoutException && e !is CancellationException)
                    CrashesHelper.logError(e, "Create session exception")
                finishWithError(wdb, work, "createUploadSession", e)
                return Result.retry()
            }
            uploadUrl = uploadSession.uploadUrl
            //Uploading data by SESSION_PART_SIZE
            file.inputStream().use { inputStream ->
                var position = 0
                var sendErrorCount = 0
                val buffer = ByteArray(SESSION_PART_SIZE)
                while (position < fileLength) {
                    val length = inputStream.read(buffer, 0, SESSION_PART_SIZE)
                    if (length < 0)
                        break

                    val uploadProgress = try {
                        wrapper.uploadBytesToSession(
                            uploadSession.uploadUrl,
                            buffer,
                            position,
                            length,
                            fileLength
                        )
                    } catch (_: CancellationException) {
                        if (needDeleteFile)
                            file.delete()
                        notificationManager?.cancel(notificationId)
                        wrapper.cancelUploadSession(uploadSession.uploadUrl)
                        finishWithError(wdb, work, "backup", "Task was cancelled")
                        Log.d("backup", "CancellationException during session upload")
                        return Result.failure(resultData)
                    } catch (e: SocketTimeoutException) {
                        ++sendErrorCount
                        return if (sendErrorCount >= 4) {
                            errorNotification(R.string.notifications_backup_error_send_part_request_error)
//                            val properties = mutableMapOf(
//                                "Source" to "Send part timeout exception",
//                                "bytesTransferred" to e.bytesTransferred.toString()
//                            )
//                            CrashesHelper.logError(e, properties, null)
                            if (needDeleteFile) {
                                file.delete()
                            }
                            finishWithError(wdb, work, "file-request.socket", e)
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
                            if (needDeleteFile) {
                                file.delete()
                            }
                            finishWithError(wdb, work, "file-request", e)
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
                    progressNotification(position, fileLength)
                    setProgress(
                        resultDataBuilder
                            .putInt(PROGRESS, min((position * 100.0 / fileLength).toInt(), 100))
                            .build()
                    )
                }
            }
            finishNotification(filename, fileLength)
            setProgress(resultDataBuilder.putInt(PROGRESS, 100).build())
            if (needDeleteFile) {
                file.delete()
            }
            finishWithSuccess(wdb, work, "backup", fileLength.toString())
            return Result.success(resultData)
        } catch (exception: Throwable) {
            if (needDeleteFile)
                file?.delete()
            when (exception) {
                is UnauthorizedException -> {
                    signInErrorNotification(R.string.notifications_backup_error_need_to_sign_in)
                    finishWithError(wdb, work, "unauthorized", "Need to sign-in")
                }

                is CancellationException -> {
                    notificationManager?.cancel(notificationId)
                    if (uploadUrl.isNotBlank())
                        wrapper.cancelUploadSession(uploadUrl)
                    finishWithError(wdb, work, "task", "Task was cancelled")
                    return Result.failure(resultData)
                }

                !is CancellationException -> {
                    finishWithError(wdb, work, "backup", exception)
                    if (exception !is SocketTimeoutException && exception !is ConnectException)
                        CrashesHelper.logError(exception, "BackupWorker.exception")

                    if (ActivityCompat.checkSelfPermission(
                            applicationContext,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        val builder = createNotificationBuilder(CHANNEL_ID, "auto_backup")
                            .setContentTitle(getString(R.string.notifications_backup_title))
                            .setContentText("Unknown error: ${exception.message}")
                            .setOngoing(false)
                            .setOnlyAlertOnce(false)
                            .setAutoCancel(true)
                        notificationManager?.notify(notificationId, builder.build())
                    } else {
                        notificationManager?.cancel(notificationId)
                    }
                }
            }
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

    private fun prepareDatabaseBackup(outputFile: File): Boolean {
        Log.d("backup", "prepare: start")
        PreferencesHelper.check(applicationContext, database)
        PreferencesHelper.backupValues(applicationContext, database.optionDao)

        Log.d("backup", "prepare: file copy start")
        val databaseCopyFile =
            File.createTempFile("dbBackup", ".sqlite", applicationContext.cacheDir)
        applicationContext.getDatabasePath("moneywallet.sqlite")
            .copyTo(databaseCopyFile, overwrite = true)
        Log.d("backup", "prepare: file copy finish")

        try {
            Log.d("backup", "prepare: disableSync start")
            DatabaseHelper.DbHelper(applicationContext, databaseCopyFile.path, null, DB_VERSION)
                .use { it.disableSync() }
            Log.d("backup", "prepare: disableSync finish")
        } catch (e: Exception) {
            CrashesHelper.logError(e, "BackupWorker.prepareDatabaseBackup.deprovision")
            databaseCopyFile.delete()
            File(databaseCopyFile.path + "-journal").delete()
            Log.d("backup", "prepare: error")
            return false
        }

//        try {
//            Log.d("backup", "prepare: vacuum start")
//            DatabaseHelper.DbHelper(applicationContext, databaseCopyFile.path, null, DB_VERSION)
//                .use { it.writableDatabase.execSQL("VACUUM;") }
//            Log.d("backup", "prepare: vacuum finish")
//        } catch (e: Exception) {
//            CrashesHelper.logError(e, "BackupWorker.prepareDatabaseBackup.vacuum")
//            databaseCopyFile.delete()
//            File(databaseCopyFile.path + "-journal").delete()
//            Log.d("backup", "prepare: error")
//            return false
//        }

        val inputStream: InputStream
        return try {
            Log.d("backup", "prepare: encrypt start")
            inputStream =
                FileInputStream(databaseCopyFile)//applicationContext.getDatabasePath("moneywallet.sqlite"))
            outputFile.outputStream().use { outputStream -> encrypt(inputStream, outputStream) }
            inputStream.close()
            databaseCopyFile.delete()
            File(databaseCopyFile.path + "-journal").delete()
            Log.d("backup", "prepare: encrypt finish")
            Log.d("backup", "prepare: finish")
            true
        } catch (e: Exception) {
            CrashesHelper.logError(e, "BackupWorker.prepareDatabaseBackup")
            Log.d("backup", "prepare: error")
            false
        }
    }

    private fun updateNotification(messageId: Int) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationManager?.cancel(notificationId)
            return
        }

        val builder = createNotificationBuilder(CHANNEL_ID, "auto_backup")
            .setContentTitle(getString(R.string.notifications_backup_title))
            .setContentText(getString(messageId))
            .setProgress(0, 0, true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(createNotificationAction(0, R.string.dialog_cancel, createCancelIndent()))
        notificationManager!!.notify(notificationId, builder.build())
    }

    private fun createCancelIndent() =
        WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)

    private fun progressNotification(progress: Int, max: Int) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationManager?.cancel(notificationId)
            return
        }

        val builder = createNotificationBuilder(CHANNEL_ID, "auto_backup")
            .setContentTitle(getString(R.string.notifications_backup_title))
            .setContentText(getString(R.string.notifications_backup_sending_file))
            .setProgress(max, progress, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                createNotificationAction(
                    0,
                    R.string.dialog_cancel,
                    createCancelIndent()
                )
            )
        notificationManager!!.notify(notificationId, builder.build())
    }

    private fun finishNotification(filename: String, size: Int) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationManager?.cancel(notificationId)
            return
        }

        val builder = createNotificationBuilder(CHANNEL_ID, "auto_backup")
            .setContentTitle(getString(R.string.notifications_backup_title))
            .setSubText(getString(R.string.notifications_backup_done))
            .setContentText(
                applicationContext.getString(
                    R.string.notifications_backup_done_status,
                    size / (1024 * 1024).toFloat(),
                    filename
                )
            )
            .setOngoing(false)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
        notificationManager!!.notify(notificationId, builder.build())
    }

    private fun errorNotification(messageId: Int) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationManager?.cancel(notificationId)
            return
        }

        val builder = createNotificationBuilder(CHANNEL_ID, "auto_backup")
            .setContentTitle(getString(R.string.notifications_backup_title))
            .setContentText(getString(messageId))
            .setOngoing(false)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
        notificationManager!!.notify(notificationId, builder.build())
    }

    private fun signInErrorNotification(messageId: Int) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationManager?.cancel(notificationId)
            return
        }

        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            Date().time.toInt(),
            Intent(applicationContext, SignInHandlerActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                putExtra(SignInHandlerActivity.SHARED_DATA_SIGN_IN, true)
                putExtra(SignInHandlerActivity.ACTION_AFTER, SignInHandlerActivity.BACKUP)
                putExtra(SignInHandlerActivity.NOTIFICATION_GROUP, "sign-in-error")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = createNotificationBuilder(CHANNEL_ID, "auto_backup")
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setContentTitle(getString(R.string.notifications_backup_title))
            .setContentText(getString(messageId))
            .setProgress(0, 0, false)
            .setOngoing(false)
            .setOnlyAlertOnce(false)
            .setAutoCancel(false)
            .setGroup("auto_backup")
            .setContentIntent(pendingIntent)
            .addAction(
                createNotificationAction(
                    0,
                    R.string.notifications_backup_signin,
                    pendingIntent
                )
            )
        notificationManager!!.notify(notificationId, builder.build())
    }

    private fun quotaReachedErrorNotification(required: Int, available: Long) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationManager?.cancel(notificationId)
            return
        }

        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            Date().time.toInt(),
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://onedrive.live.com/?ocid=PROD%5FOneDrive%2DWeb%5FSuiteNav%5FNormal%5FHeaderDiamond&v=managestorage")
            ),
            PendingIntent.FLAG_IMMUTABLE
        )

        val megabytesDivider = 1024.0 * 1024.0
        val builder = createNotificationBuilder(CHANNEL_ID, "auto_backup")
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setContentTitle(getString(R.string.notifications_backup_title))
            .setContentText(
                getString(
                    R.string.notifications_backup_quota_issue,
                    required / megabytesDivider,
                    available / megabytesDivider
                )
            )
            .setProgress(0, 0, false)
            .setOngoing(false)
            .setOnlyAlertOnce(false)
            .setAutoCancel(false)
            .setGroup("auto_backup")
            .setContentIntent(pendingIntent)
            .addAction(
                createNotificationAction(
                    0,
                    R.string.notifications_backup_quota_control,
                    pendingIntent
                )
            )
        notificationManager!!.notify(notificationId, builder.build())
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
        const val CHANNEL_ID = "database_backup_channel"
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
                    ExistingPeriodicWorkPolicy.UPDATE,
                    backupWorkRequest
                )
        }

        fun cancelPeriodically(context: Context) =
            WorkManager.getInstance(context).cancelAllWorkByTag(PERIODIC_JOB_UNIQUE_NAME)

        fun cancelAllSingle(context: Context) =
            WorkManager.getInstance(context).cancelAllWorkByTag(JOB_UNIQUE_NAME)
    }
}
