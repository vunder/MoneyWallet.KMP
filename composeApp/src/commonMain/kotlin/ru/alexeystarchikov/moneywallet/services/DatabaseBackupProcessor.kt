package ru.alexeystarchikov.moneywallet.services

import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.char
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.notifications_backup_done
import moneywallet.composeapp.generated.resources.notifications_backup_done_status
import moneywallet.composeapp.generated.resources.notifications_backup_error_database_prepare
import moneywallet.composeapp.generated.resources.notifications_backup_error_need_to_sign_in
import moneywallet.composeapp.generated.resources.notifications_backup_error_send_part_request_error
import moneywallet.composeapp.generated.resources.notifications_backup_error_session_request_error
import moneywallet.composeapp.generated.resources.notifications_backup_error_sign_in_error
import moneywallet.composeapp.generated.resources.notifications_backup_preparing
import moneywallet.composeapp.generated.resources.notifications_backup_quota_issue
import moneywallet.composeapp.generated.resources.notifications_backup_sending_file
import moneywallet.composeapp.generated.resources.notifications_backup_title
import moneywallet.composeapp.generated.resources.notifications_backup_cancelled
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageFactory
import ru.alexeystarchikov.moneywallet.cloud.UnauthorizedException
import ru.alexeystarchikov.moneywallet.cloud.models.UploadResult
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.DatabaseBackupNotifier
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import kotlin.math.min
import kotlin.uuid.Uuid

class DatabaseBackupProcessor(
    private val notifier: DatabaseBackupNotifier,
    private val authenticator: AuthLayerWrapper,
    private val preferences: DatabasePreferenceAccessor,
    private val cloudStorageFactory: CloudStorageFactory,
    private val timeService: TimeService,
    private val fileManager: FileManager,
    private val database: IMoneyWalletDatabase,
    private val reportEnumerator: ReportEnumerator,
    private val storageProvider: CustomReportStorageProvider,
    private val syncPreferences: SynchronizationPreferenceAccessor,
    private val preferencesToBackup: List<PreferenceBackupRestore>,
    private val platform: Platform,
    private val crashLogger: CrashLogger
) {
    suspend fun process(
        authenticationHeader: String?,
        sourceFilename: String?,
        isPeriodicBackup: Boolean,
        cancellationParamGetter: () -> Any
    ): BackupOutcome {
        notifier.init()
        updateNotification(Res.string.notifications_backup_preparing, cancellationParamGetter())

        var authHeader = authenticationHeader
        if (authHeader.isNullOrBlank()) {
            if (!initCloudStorage()) {
                signInErrorNotification(
                    Res.string.notifications_backup_error_sign_in_error,
                    preferences.autoBackupAuthProviderFlow.first().name
                )
                return BackupOutcome.SignInError
            } else {
                authHeader = authenticator.authHeader
            }
        }
        val wrapper = cloudStorageFactory.getStorage(authHeader)
        var uploadUrl = ""

        val backupFolder = fileManager.getBackupsFolder()
        var filePath: String? = ""

        try {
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
                        crashLogger,
                        performVacuum = true
                    )
                ) {
                    errorNotification(Res.string.notifications_backup_error_database_prepare)
                    return BackupOutcome.Failed
                }
                encryptedBackupPath.toString()
            } else {
                sourceFilename
            }

            // Checking available space
            val fileLength = fileManager.getFileSize(filePath).toInt()
            val quotaInfo = wrapper.getQuota()
            Log.d(this::class.simpleName!!, "Quota is $quotaInfo")
            if (quotaInfo.remaining < fileLength) {
                SystemFileSystem.delete(Path(filePath))
                quotaReachedErrorNotification(fileLength, quotaInfo.remaining)
                return BackupOutcome.QuotaError
            }

            // Create folder
            wrapper.createFolder("/MoneyWallet/Backup")

            //Uploading file
            updateNotification(
                Res.string.notifications_backup_sending_file,
                cancellationParamGetter()
            )
            val filename = if (isPeriodicBackup)
                "$timestamp-auto.sqlite"
            else
                "$timestamp.sqlite"

            //Creating upload session
            val uploadSession = try {
                wrapper.createUploadSession("/MoneyWallet/Backup", filename)
            } catch (e: Throwable) {
                SystemFileSystem.delete(Path(filePath))
                if (e is CancellationException)
                    cancelledNotification()
                else
                    errorNotification(
                        Res.string.notifications_backup_error_session_request_error,
                        e.message ?: e.toString()
                    )
                if (e !is SocketTimeoutException && e !is CancellationException)
                    crashLogger.logError(e, "Create session exception")
                return BackupOutcome.Retry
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
                                cancelledNotification()
                                runBlocking(Dispatchers.IO + SupervisorJob()) {
                                    wrapper.cancelUploadSession(uploadSession.url)
                                    uploadUrl = ""
                                }
                                Log.d("backup", "CancellationException during session upload")
                                return BackupOutcome.Interrupted
                            } catch (e: SocketTimeoutException) {
                                ++sendErrorCount
                                if (sendErrorCount >= 4) {
                                    errorNotification(
                                        Res.string.notifications_backup_error_send_part_request_error,
                                        e.message ?: e.toString()
                                    )
                                    val properties = mutableMapOf(
                                        "Source" to "Send part timeout exception",
//                                "bytesTransferred" to e.bytesTransferred.toString()
                                    )
                                    crashLogger.logError(e, properties)
                                    SystemFileSystem.delete(Path(filePath))
                                    runBlocking(Dispatchers.IO + SupervisorJob()) {
                                        wrapper.cancelUploadSession(uploadSession.url)
                                        uploadUrl = ""
                                    }
                                    return BackupOutcome.Retry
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
                                crashLogger.logError(e, properties)

                                ++sendErrorCount
                                if (sendErrorCount >= 4) {
                                    errorNotification(
                                        Res.string.notifications_backup_error_send_part_request_error,
                                        e.message ?: e.toString()
                                    )
                                    runBlocking(Dispatchers.IO + SupervisorJob()) {
                                        wrapper.cancelUploadSession(uploadSession.url)
                                        uploadUrl = ""
                                    }
                                    SystemFileSystem.delete(Path(filePath))
                                    return BackupOutcome.Retry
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
                        progressNotification(
                            position + length,
                            fileLength,
                            cancellationParamGetter()
                        )
//                    setProgress(
//                        resultDataBuilder
//                            .putInt(PROGRESS, uploadPercentage)
//                            .build()
//                    )
                    }
                }
            }
            Log.d("backup", "Upload done")
            finishNotification(filename, fileLength)
//            setProgress(resultDataBuilder.putInt(PROGRESS, 100).build())
            SystemFileSystem.delete(Path(filePath))
            preferences.setAutoBackupFailures(0)
            preferences.setLastBackupDate(timeService.getLocalDateTime())
            return BackupOutcome.Success
        } catch (exception: Throwable) {
            filePath?.let {
                try {
                    SystemFileSystem.delete(Path(it))
                } catch (_: Throwable) {
                }
            }

            if (exception is UnauthorizedException) {
                authenticator.signOut().first()
                signInErrorNotification(
                    Res.string.notifications_backup_error_need_to_sign_in,
                    preferences.autoBackupAuthProviderFlow.first().name
                )
            } else {
                if (uploadUrl.isNotBlank()) {
                    runBlocking(Dispatchers.IO + SupervisorJob()) {
                        wrapper.cancelUploadSession(uploadUrl)
                    }
                }
                when (exception) {
                    is CancellationException -> {
                        cancelledNotification()
                    }

                    !is CancellationException -> {
                        if (exception !is SocketTimeoutException
                            && exception !is ConnectTimeoutException
                            && exception::class.simpleName?.contains("UnknownHostException") != true
                        )
                            crashLogger.logError(exception, "BackupWorker.exception")

                        notifier.genericError(
                            getString(Res.string.notifications_backup_title),
                            "Unknown error: ${exception.message}",
                            ""
                        )
                    }
                }
            }
            return when (exception) {
                is UnauthorizedException -> BackupOutcome.SignInError
                is CancellationException -> BackupOutcome.Interrupted
                else -> BackupOutcome.Failed
            }
        }
    }

    private suspend fun updateNotification(messageId: StringResource, p: Any) {
        notifier.update(
            getString(Res.string.notifications_backup_title),
            getString(messageId),
            p
        )
    }

    private suspend fun progressNotification(progress: Int, max: Int, p: Any) {
        notifier.progress(
            getString(Res.string.notifications_backup_title),
            getString(Res.string.notifications_backup_sending_file),
            progress,
            max,
            p
        )
    }

    private suspend fun finishNotification(filename: String, size: Int) {
        notifier.finish(
            getString(Res.string.notifications_backup_title),
            getString(
                Res.string.notifications_backup_done_status,
                platform.formatNumber(size / (1024 * 1024).toFloat(), 2),
                filename
            ),
            getString(Res.string.notifications_backup_done)
        )
    }

    // the coroutine is already cancelled here, so getString must not be cancelled too
    private suspend fun cancelledNotification() = withContext(NonCancellable) {
        notifier.cancelled(
            getString(Res.string.notifications_backup_title),
            getString(Res.string.notifications_backup_cancelled)
        )
    }

    private suspend fun errorNotification(messageId: StringResource, additionalText: String = "") {
        notifier.genericError(
            getString(Res.string.notifications_backup_title),
            getString(messageId),
            additionalText
        )
    }

    private suspend fun signInErrorNotification(messageId: StringResource, backupProvider: String) {
        notifier.signinError(
            getString(Res.string.notifications_backup_title),
            getString(messageId, backupProvider)
        )
    }

    private suspend fun quotaReachedErrorNotification(required: Int, available: Long) {
        val megabytesDivider = 1024.0 * 1024.0
        notifier.quotaError(
            getString(Res.string.notifications_backup_title),
            getString(
                Res.string.notifications_backup_quota_issue,
                platform.formatNumber(required / megabytesDivider, 2),
                platform.formatNumber(available / megabytesDivider, 2)
            )
        )
    }

    private suspend fun initCloudStorage(): Boolean {
//        val channel = Channel<AuthState>()
//        if (!authenticator.initialize())
//            return false
//
//        val handler = CoroutineExceptionHandler { context, throwable ->
//            crashLogger.logError(throwable, "DatabaseBackupProcessor.CoroutineExceptionHandler")
//        }
//        val s = CoroutineScope(Dispatchers.IO + Job() + handler).launch {
//            authenticator.currentState.let { state ->
//                if (state.isDeterministic()) {
//                    channel.send(state)
//                    this.cancel()
//                }
//            }
//            authenticator.state
//                .filter { it.isDeterministic() }
//                .collect { state ->
//                    channel.send(state)
//                    this.cancel()
//                }
//        }
//        val s1 = CoroutineScope(Dispatchers.IO + Job() + handler).launch {
//            delay(10_000)
//            s.cancelAndJoin()
//        }
//        val state = channel.receiveCatching()
//        s1.cancelAndJoin()
//        s.cancelAndJoin()
//        return state.isSuccess && state.getOrNull() == AuthState.SignedIn && authenticator.authHeader.isNotBlank()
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

    companion object {
        private const val SESSION_PART_SIZE = 327680
    }
}
