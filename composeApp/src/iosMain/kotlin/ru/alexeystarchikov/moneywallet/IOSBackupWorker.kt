package ru.alexeystarchikov.moneywallet

import io.ktor.client.network.sockets.SocketTimeoutException
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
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
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import me.kosert.flowbus.GlobalBus
import nl.jacobras.humanreadable.HumanReadable
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageFactory
import ru.alexeystarchikov.moneywallet.cloud.UnauthorizedException
import ru.alexeystarchikov.moneywallet.cloud.models.UploadResult
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ToastMessageEvent
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.min
import kotlin.uuid.Uuid

@OptIn(ExperimentalForeignApi::class, ExperimentalEncodingApi::class)
class IOSBackupWorker(
    private var authHeader: String? = null,
    private var sourceFilename: String? = null,
    private val authenticator: AuthLayerWrapper,
    private val wdb: IWorkDatabase,
    private val database: IMoneyWalletDatabase,
    private val preferencesToBackup: List<PreferenceBackupRestore>,
    private val reportEnumerator: ReportEnumerator,
    private val storageProvider: CustomReportStorageProvider,
    private val cloudStorageFactory: CloudStorageFactory,
    private val preferences: DatabasePreferenceAccessor,
    private val syncPreferences: SynchronizationPreferenceAccessor,
    private val timeService: TimeService,
    private val fileManager: FileManager
) {
    suspend fun processWork(wdb: IWorkDatabase, work: Work) {
//        if (database.openHelper.readableDatabase.inTransaction())
//            return Result.retry()

//        setProgress(resultData)
        //Creating notification
//        createNotificationChannel()
//        notificationManager = NotificationManagerCompat.from(applicationContext)
//        updateNotification(R.string.notifications_backup_preparing)

        if (authHeader.isNullOrBlank()) {
            if (!initCloudStorage()) {
//                signInErrorNotification(
//                    R.string.notifications_backup_error_sign_in_error,
//                    preferences.autoBackupAuthProviderFlow.first().name
//                )
//                finishWithError(wdb, work, "authHeader", "OneDrive sign-in error")
//                return Result.failure(resultData)
                return
            } else {
                authHeader = authenticator.authHeader
            }
        }
        val wrapper = cloudStorageFactory.getStorage(authHeader ?: "")
        var uploadUrl = ""

        val backupFolder = fileManager.getBackupsFolder()
        fileManager.startUsage(backupFolder).use { backupFolderUsage ->
            var filePath: String? = ""
            try {
                GlobalBus.post(
                    ToastMessageEvent(
                        "Starting backup...",
                        ToastMessageEvent.ToastDurationType.LONG
                    )
                )
//            setProgress(resultDataBuilder.putInt(PROGRESS, 0).build())

                val timestamp = LocalDateTime.Format {
                    year()
                    char('-')
                    monthNumber()
                    char('-')
                    day()
                    char('-')
                    hour()
                    char('-')
                    minute()
                    char('-')
                    second()
                }.format(timeService.getLocalDateTime())

                // Preparing backup: get copy of the file, disable sync, shrink db, encrypt result
                filePath = if (sourceFilename.isNullOrBlank()) {
                    val databaseFullPath = fileManager.getDatabasePath("moneywallet.sqlite")
                    val encryptedBackupPath = Path(backupFolder, "${Uuid.new()}.sqlite")
                    SystemFileSystem.createDirectories(backupFolder)
                    if (!DatabaseHelper.prepareDatabaseBackup(
                            database,
                            preferencesToBackup,
                            reportEnumerator,
                            storageProvider,
                            databaseFullPath,
                            fileManager.getDatabasePath("dbBackup_${Uuid.new()}.sqlite"),
                            encryptedBackupPath,
                            syncEnabled = syncPreferences.syncEnabledFlow.first(),
                            performVacuum = true
                        )
                    ) {
//                    errorNotification(R.string.notifications_backup_error_database_prepare)
//                    finishWithError(
//                        wdb,
//                        work,
//                        "prepareBackup",
//                        "Error while preparing database  backup"
//                    )
//                    return Result.failure(resultData)
                        return
                    }
                    encryptedBackupPath.toString()
                } else {
                    sourceFilename
                }

                // Checking available space
                val attributes =
                    NSFileManager.defaultManager().attributesOfItemAtPath(filePath!!, null)
                val sizeFromAttributes = attributes?.get(NSFileSize) as? Long
                val fileLength = (sizeFromAttributes ?: 0).toInt()
                val quotaInfo = wrapper.getQuota()
                if (quotaInfo.remaining < fileLength) {
                    SystemFileSystem.delete(Path(filePath))
//                quotaReachedErrorNotification(fileLength, quotaInfo.remaining)
//                finishWithError(wdb, work, "quotaInfo", "Quota limit reached")
//                return Result.failure(resultData)
                    return
                }

                // Create folder
                wrapper.createFolder("/MoneyWallet/Backup")

                //Uploading file
//            updateNotification(R.string.notifications_backup_sending_file)
//            val filename = if (tags.contains(PERIODIC_JOB_UNIQUE_NAME))
//                "$timestamp-auto.sqlite"
//            else
//                "$timestamp.sqlite"
                val filename = "$timestamp.sqlite"

                //Creating upload session
                val uploadSession = try {
                    wrapper.createUploadSession("/MoneyWallet/Backup", filename)
                } catch (e: Throwable) {
                    SystemFileSystem.delete(Path(filePath))
//                if (e is CancellationException)
//                    notificationManager?.cancel(notificationId)
//                else
//                    errorNotification(
//                        R.string.notifications_backup_error_session_request_error,
//                        e.message ?: e.toString()
//                    )
//                if (e !is UnknownHostException && e !is SocketTimeoutException && e !is CancellationException)
//                    CrashesHelper.logError(e, "Create session exception")
//                finishWithError(wdb, work, "createUploadSession", e)
//                return Result.retry()
                    return
                }
                uploadUrl = uploadSession.url
                //Uploading data by SESSION_PART_SIZE
                SystemFileSystem.source(Path(filePath)).use { source ->
                    source.buffered().use { inputStream ->
                        var position = 0
                        var sendErrorCount = 0
                        while (position < fileLength) {
                            val buffer =
                                inputStream.readByteArray(SESSION_PART_SIZE.coerceAtMost(fileLength - position))
                            val length = buffer.size
                            if (length < 0)
                                break

                            var uploadSuccess: Boolean
                            var uploadProgress = UploadResult(emptyArray())
                            do {
                                try {
                                    uploadProgress = wrapper.uploadBytesToSession(
                                        uploadSession.url,
                                        buffer,
                                        position,
                                        length,
                                        fileLength
                                    )
                                    uploadSuccess = true
                                } catch (_: CancellationException) {
                                    SystemFileSystem.delete(Path(filePath))
//                        notificationManager?.cancel(notificationId)
                                    wrapper.cancelUploadSession(uploadSession.url)
//                        finishWithError(wdb, work, "backup", "Task was cancelled")
                                    Log.d("backup", "CancellationException during session upload")
//                        return Result.failure(resultData)
                                    return
                                } catch (e: SocketTimeoutException) {
                                    ++sendErrorCount
                                    if (sendErrorCount >= 4) {
//                            errorNotification(
//                                R.string.notifications_backup_error_send_part_request_error,
//                                e.message ?: e.toString()
//                            )
                                        val properties = mutableMapOf(
                                            "Source" to "Send part timeout exception",
//                                "bytesTransferred" to e.bytesTransferred.toString()
                                        )
                                        CrashesHelper.logError(e, properties)
                                        SystemFileSystem.delete(Path(filePath))
//                            finishWithError(wdb, work, "file-request.socket", e)
                                        wrapper.cancelUploadSession(uploadSession.url)
//                            Result.retry()
                                        return
                                    } else {
                                        uploadSuccess = false
                                    }
                                } catch (e: Throwable) {
                                    Log.d("", "will try to rewind $length bytes")
                                    // Trying to get back to previous position in the stream
                                    val properties = hashMapOf(
                                        "Source" to "Send part exception",
                                        "position" to position.toString(),
                                        "length" to length.toString(),
                                        "fileLength" to fileLength.toString(),
                                        "sendErrorCount" to sendErrorCount.toString()
                                    )
                                    CrashesHelper.logError(e, properties)

                                    ++sendErrorCount
                                    if (sendErrorCount >= 4) {
//                            errorNotification(
//                                R.string.notifications_backup_error_send_part_request_error,
//                                e.message ?: e.toString()
//                            )
                                        wrapper.cancelUploadSession(uploadSession.url)
                                        SystemFileSystem.delete(Path(filePath))
//                            finishWithError(wdb, work, "file-request", e)
//                            Result.retry()
                                        return
                                    } else {
                                        uploadSuccess = false
                                    }
                                }
                            } while (!uploadSuccess)

                            val uploadPercentage =
                                min(((position + length) * 100.0 / fileLength).toInt(), 100)
                            Log.d(
                                "backup",
                                "Upload progress ${position + length}/$fileLength, $uploadPercentage%"
                            )
                            if (uploadProgress.x.isEmpty()) {
                                position += SESSION_PART_SIZE
                            } else {
                                val chunks = uploadProgress.x[0].split("-".toRegex()).map {
                                    it.toIntOrNull() ?: -1
                                }
                                position = chunks[0]
                            }
                            progressNotification(position + length, fileLength)
//                    setProgress(
//                        resultDataBuilder
//                            .putInt(PROGRESS, uploadPercentage)
//                            .build()
//                    )
                        }
                    }
                }
                Log.d("backup", "Upload done")
//            finishNotification(filename, fileLength)
//            setProgress(resultDataBuilder.putInt(PROGRESS, 100).build())
                SystemFileSystem.delete(Path(filePath))
//            finishWithSuccess(wdb, work, "backup", fileLength.toString())
//            return Result.success(resultData)
                GlobalBus.post(
                    ShowSnackbarMessageEvent(
                        "Backup was successfully completed\nUploaded ${
                            HumanReadable.fileSize(
                                fileLength.toLong(),
                                2
                            )
                        } to \"$filename\" file"
                    )
                )
//            GlobalBus.post(
//                InformationNotification(
//                    title = "Creating database backup",
//                    message = "Backup was successfully completed\nUploaded ${
//                        HumanReadable.fileSize(
//                            fileLength.toLong(),
//                            2
//                        )
//                    } to \"$filename\" file"
//                )
//            )
                return
            } catch (exception: Throwable) {
                filePath?.let {
                    try {
                        SystemFileSystem.delete(Path(it))
                    } catch (_: Throwable) {
                    }
                }

                if (exception is UnauthorizedException) {
                    authenticator.signOut().first()
//                signInErrorNotification(
//                    R.string.notifications_backup_error_need_to_sign_in,
//                    preferences.autoBackupAuthProviderFlow.first().name
//                )
//                finishWithError(wdb, work, "unauthorized", "Need to sign-in")
                } else {
                    if (uploadUrl.isNotBlank())
                        wrapper.cancelUploadSession(uploadUrl)
                    when (exception) {
                        is CancellationException -> {
//                        notificationManager?.cancel(notificationId)
                            if (uploadUrl.isNotBlank())
                                wrapper.cancelUploadSession(uploadUrl)
//                        finishWithError(wdb, work, "task", "Task was cancelled")
                        }

                        !is CancellationException -> {
//                        finishWithError(wdb, work, "backup", exception)
//                        if (exception !is SocketTimeoutException && exception !is ConnectException)
//                            CrashesHelper.logError(exception, "BackupWorker.exception")

//                        if (ActivityCompat.checkSelfPermission(
//                                applicationContext,
//                                Manifest.permission.POST_NOTIFICATIONS
//                            ) == PackageManager.PERMISSION_GRANTED
//                        ) {
//                            val builder = createNotificationBuilder(CHANNEL_ID, "auto_backup")
//                                .setContentTitle(getString(R.string.notifications_backup_title))
//                                .setContentText("Unknown error: ${exception.message}")
//                                .setOngoing(false)
//                                .setOnlyAlertOnce(false)
//                                .setAutoCancel(true)
//                                .setGroup("auto_backup")
//
//                            notificationManager?.notify(notificationId, builder.build())
//                        } else {
//                            notificationManager?.cancel(notificationId)
//                        }
                        }
                    }
                }
//            return Result.failure(resultData)
                return
            }
        }
    }

    private suspend fun initCloudStorage(): Boolean {
        val channel = Channel<Boolean>()
        authenticator.initialize()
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

    private fun progressNotification(progress: Int, max: Int) {
        GlobalBus.post(
            ToastMessageEvent(
                "Upload progress ${(progress / max.toFloat() * 100).toInt()}%...",
                ToastMessageEvent.ToastDurationType.SHORT
            )
        )
    }

    companion object {
        const val PERIODIC_JOB_UNIQUE_NAME = "periodic_autoBackup"
        const val JOB_UNIQUE_NAME = "autoBackup"
        const val ANY_JOB_UNIQUE_NAME = "any_backup_task"
        const val PROGRESS = "progress"
        const val CHANNEL_ID = "database_backup_channel"
        private const val SESSION_PART_SIZE = 327680
        const val AUTH_HEADER = "AuthHeader"
        const val FILENAME = "Filename"
    }
}