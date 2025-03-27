package ru.alexeystarchikov.moneywallet.services

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.char
import ru.alexeystarchikov.moneywallet.BasicCoroutineWorker
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.SignInHandlerActivity
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageFactory
import ru.alexeystarchikov.moneywallet.cloud.UnauthorizedException
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.models.worklog.LaunchType
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import java.io.File
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Date
import java.util.concurrent.TimeUnit
import kotlin.math.absoluteValue
import kotlin.math.min
import kotlin.random.Random

class BackupWorker(
    context: Context,
    workerParams: WorkerParameters,
    private val authenticator: AuthLayerWrapper,
    wdb: WorkDatabase,
    private val database: MoneyWalletDatabase,
    private val preferencesToBackup: List<PreferenceBackupRestore>,
    private val reportEnumerator: ReportEnumerator,
    private val storageProvider: CustomReportStorageProvider,
    private val cloudStorageFactory: CloudStorageFactory,
    private val preferences: DatabasePreferenceAccessor,
    private val timeService: TimeService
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
//        if (database.openHelper.readableDatabase.inTransaction())
//            return Result.retry()

        setProgress(resultData)
        //Creating notification
        createNotificationChannel()
        notificationManager = NotificationManagerCompat.from(applicationContext)
        updateNotification(R.string.notifications_backup_preparing)

        var authHeader = inputData.getString(AUTH_HEADER)
        if (authHeader.isNullOrBlank()) {
            if (!initCloudStorage()) {
                signInErrorNotification(
                    R.string.notifications_backup_error_sign_in_error,
                    preferences.autoBackupAuthProviderFlow.first().name
                )
                finishWithError(wdb, work, "authHeader", "OneDrive sign-in error")
                return Result.failure(resultData)
            } else {
                authHeader = authenticator.authHeader
            }
        }
        val wrapper = cloudStorageFactory.getStorage(authHeader)
        var uploadUrl = ""
        var file: File? = null

        try {
            setProgress(resultDataBuilder.putInt(PROGRESS, 0).build())

            val timestamp = LocalDateTime.Format {
                year()
                char('-')
                monthNumber()
                char('-')
                dayOfMonth()
                char('-')
                hour()
                char('-')
                minute()
                char('-')
                second()
            }.format(timeService.getLocalDateTime())

            // Preparing backup: get copy of the file, disable sync, shrink db, encrypt result
            val sourceFilename = inputData.getString(FILENAME)
            file = if (sourceFilename.isNullOrBlank()) {
                val encryptedBackup =
                    File.createTempFile("dbBackup", ".sqlite", applicationContext.cacheDir)
                if (!DatabaseHelper.prepareDatabaseBackup(
                        database,
                        preferencesToBackup,
                        reportEnumerator,
                        storageProvider,
                        applicationContext,
                        encryptedBackup,
                        false
                    )
                ) {
                    errorNotification(R.string.notifications_backup_error_database_prepare)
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
                file.delete()
                quotaReachedErrorNotification(fileLength, quotaInfo.remaining)
                finishWithError(wdb, work, "quotaInfo", "Quota limit reached")
                return Result.failure(resultData)
            }

            // Create folder
            wrapper.createFolder("/MoneyWallet/Backup")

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
                file.delete()
                if (e is CancellationException)
                    notificationManager?.cancel(notificationId)
                else
                    errorNotification(
                        R.string.notifications_backup_error_session_request_error,
                        e.message ?: e.toString()
                    )
                if (e !is UnknownHostException && e !is SocketTimeoutException && e !is CancellationException)
                    CrashesHelper.logError(e, "Create session exception")
                finishWithError(wdb, work, "createUploadSession", e)
                return Result.retry()
            }
            uploadUrl = uploadSession.url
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
                            uploadSession.url,
                            buffer,
                            position,
                            length,
                            fileLength
                        )
                    } catch (_: CancellationException) {
                        file.delete()
                        notificationManager?.cancel(notificationId)
                        wrapper.cancelUploadSession(uploadSession.url)
                        finishWithError(wdb, work, "backup", "Task was cancelled")
                        Log.d("backup", "CancellationException during session upload")
                        return Result.failure(resultData)
                    } catch (e: SocketTimeoutException) {
                        ++sendErrorCount
                        return if (sendErrorCount >= 4) {
                            errorNotification(
                                R.string.notifications_backup_error_send_part_request_error,
                                e.message ?: e.toString()
                            )
//                            val properties = mutableMapOf(
//                                "Source" to "Send part timeout exception",
//                                "bytesTransferred" to e.bytesTransferred.toString()
//                            )
//                            CrashesHelper.logError(e, properties, null)
                            file.delete()
                            finishWithError(wdb, work, "file-request.socket", e)
                            wrapper.cancelUploadSession(uploadSession.url)
                            Result.retry()
                        } else {
                            continue
                        }
                    } catch (e: Throwable) {
                        // Trying to get back to previous position in the stream
                        val skipped = inputStream.skip(-length.toLong())
                        val absSkipped = skipped.absoluteValue.toInt()
                        val properties = hashMapOf(
                            "Source" to "Send part exception",
                            "position" to position.toString(),
                            "length" to length.toString(),
                            "fileLength" to fileLength.toString(),
                            "skipped" to skipped.toString(),
                            "absSkipped" to absSkipped.toString(),
                            "sendErrorCount" to sendErrorCount.toString()
                        )
                        CrashesHelper.logError(e, properties)

                        if (absSkipped != length && absSkipped > 0) {
                            position += length - absSkipped
                        }
                        ++sendErrorCount
                        return if (sendErrorCount >= 4) {
                            errorNotification(
                                R.string.notifications_backup_error_send_part_request_error,
                                e.message ?: e.toString()
                            )
                            wrapper.cancelUploadSession(uploadSession.url)
                            file.delete()
                            finishWithError(wdb, work, "file-request", e)
                            Result.retry()
                        } else {
                            continue
                        }
                    }
                    val uploadPercentage = min((position * 100.0 / fileLength).toInt(), 100)
                    if (uploadProgress.x.isEmpty()) {
                        position += SESSION_PART_SIZE
                    } else {
                        val chunks = uploadProgress.x[0].split("-".toRegex()).map {
                            it.toIntOrNull() ?: -1
                        }
                        position = chunks[0]
                    }
                    Log.d("backup", "Upload progress $position/$fileLength, $uploadPercentage%")
                    progressNotification(position, fileLength)
                    setProgress(
                        resultDataBuilder
                            .putInt(PROGRESS, uploadPercentage)
                            .build()
                    )
                }
            }
            Log.d("backup", "Upload done")
            finishNotification(filename, fileLength)
            setProgress(resultDataBuilder.putInt(PROGRESS, 100).build())
            file.delete()
            finishWithSuccess(wdb, work, "backup", fileLength.toString())
            return Result.success(resultData)
        } catch (exception: Throwable) {
            file?.delete()

            if (exception is UnauthorizedException) {
                authenticator.signOut().first()
                signInErrorNotification(
                    R.string.notifications_backup_error_need_to_sign_in,
                    preferences.autoBackupAuthProviderFlow.first().name
                )
                finishWithError(wdb, work, "unauthorized", "Need to sign-in")
            } else {
                if (uploadUrl.isNotBlank())
                    wrapper.cancelUploadSession(uploadUrl)
                when (exception) {
                    is CancellationException -> {
                        notificationManager?.cancel(notificationId)
                        if (uploadUrl.isNotBlank())
                            wrapper.cancelUploadSession(uploadUrl)
                        finishWithError(wdb, work, "task", "Task was cancelled")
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
                                .setGroup("auto_backup")

                            notificationManager?.notify(notificationId, builder.build())
                        } else {
                            notificationManager?.cancel(notificationId)
                        }
                    }
                }
            }
            return Result.failure(resultData)
        }
    }

    private fun createNotificationChannel() {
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
            .addAction(
                createNotificationAction(
                    0,
                    R.string.dialog_cancel,
                    createCancelIndent()
                )
            )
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

    private fun errorNotification(messageId: Int, additionalText: String = "") {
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
            .apply { if (additionalText.isNotBlank()) setSubText(additionalText) }
            .setOngoing(false)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
        notificationManager!!.notify(notificationId, builder.build())
    }

    private fun signInErrorNotification(messageId: Int, backupProvider: String) {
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
                putExtra(SignInHandlerActivity.BACKUP_SIGN_IN, true)
                putExtra(SignInHandlerActivity.ACTION_AFTER, SignInHandlerActivity.BACKUP)
                putExtra(SignInHandlerActivity.NOTIFICATION_GROUP, "auto_backup")
                putExtra(SignInHandlerActivity.NOTIFICATION_ID, notificationId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = createNotificationBuilder(CHANNEL_ID, "auto_backup")
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setContentTitle(getString(R.string.notifications_backup_title))
            .setContentText(getString(messageId, backupProvider))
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
                "https://onedrive.live.com/?ocid=PROD%5FOneDrive%2DWeb%5FSuiteNav%5FNormal%5FHeaderDiamond&v=managestorage".toUri()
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

    private suspend fun initCloudStorage(): Boolean {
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
