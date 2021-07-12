package ru.alexeystarchikov.moneywallet.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.work.WorkerParameters
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import ru.alexeystarchikov.moneywallet.BasicCoroutineWorker
import ru.alexeystarchikov.moneywallet.Encryption.encrypt
import ru.alexeystarchikov.moneywallet.MainActivity
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.services.notifications.models.Token
import ru.alexeystarchikov.moneywallet.services.notifications.models.UploadSession
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.readString
import ru.alexeystarchikov.moneywallet.services.notifications.models.UploadProgress
import ru.gildor.coroutines.okhttp.await
import java.io.FileInputStream
import java.io.InputStream
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class BackupWorker(context: Context, workerParams: WorkerParameters) : BasicCoroutineWorker(context, workerParams) {
    private var builder: Notification.Builder? = null
    private var notificationManager: NotificationManagerCompat? = null
    private val notificationId = Random.nextInt()
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun doWork(): Result {
        notifyStatus(progress = true, success = true)
        setProgress(resultData)
        //Creating notification
        createNotificationChannel()
        @Suppress("DEPRECATION")
        builder = createNotificationBuilder(CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setContentTitle(getString(R.string.notifications_backup_title))
            .setProgress(0, 0, true)
        notificationManager = NotificationManagerCompat.from(applicationContext)
        updateNotification(R.string.notifications_backup_preparing)

        try {
            //Getting refresh token
            val livePreferences = applicationContext.getSharedPreferences("com.microsoft.live", Context.MODE_PRIVATE)
            val refreshToken = livePreferences.getString("refresh_token", "")
            if (refreshToken.isNullOrBlank()) {
                //No refresh token
                signInErrorNotification(R.string.notifications_backup_error_need_to_sign_in)
                notifyStatus(progress = false, success = false)
                return Result.failure(resultData)
            }
            val client = OkHttpClient.Builder()
                    .build()

            //Refreshing token
            val tokenBody: RequestBody = FormBody.Builder()
                    .add("client_id", "30f8b66a-50e7-4c81-8090-ff3d2fd0b960")
                    .add("redirect_uri", "https://login.live.com/oauth20_desktop.srf")
                    .add("refresh_token", refreshToken)
                    .add("grant_type", "refresh_token")
                    .build()
            val tokenRequest = Request.Builder()
                    .url("https://login.live.com/oauth20_token.srf")
                    .post(tokenBody)
                    .build()
            val token: Token
            try {
                val tokenResponse = client.newCall(tokenRequest).await()
                if (tokenResponse.code != 200 || tokenResponse.body == null) {
                    signInErrorNotification(R.string.notifications_backup_error_sign_in_error)
                    notifyStatus(progress = false, success = false)
                    return Result.failure(resultData)
                }
                val tokenString = tokenResponse.body!!.readString()
                tokenResponse.close()
                token = json.decodeFromString(tokenString)
                livePreferences.edit().putString("refresh_token", token.refreshToken).apply()
            } catch (e: Exception) {
                CrashesHelper.logError(e, "Getting token exception")
                errorNotification(R.string.notifications_backup_error_sign_in_request_error)
                notifyStatus(progress = false, success = false)
                return Result.retry()
            }

            //Uploading file
            updateNotification(R.string.notifications_backup_sending_file)
            val sdf = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.getDefault())

            val filename = "${sdf.format(Calendar.getInstance(Locale.getDefault()).time)}-auto.sqlite"
            //Creating upload session
            val sessionRequest = Request.Builder()
                    .url("https://api.onedrive.com/v1.0/drive/root:/MoneyWallet/Backup/$filename:/createUploadSession")
                    .addHeader("Authorization", "bearer ${token.accessToken}")
                    .post("{\"item\": {\"name\": \"$filename\", \"@microsoft.graph.conflictBehavior\": \"rename\"}}".toRequestBody("application/json".toMediaType()))
                    .build()
            val sessionResponse: Response
            try {
                sessionResponse = client.newCall(sessionRequest).await()
                if (!sessionResponse.isSuccessful) {
                    if (sessionResponse.body != null) {
                        Log.e(TAG, """
     Session create error:
     ${sessionResponse.body!!}
     """.trimIndent())
                    }
                    errorNotification(R.string.notifications_backup_error_session_response_error)
                    CrashesHelper.logError(sessionResponse, "Create session error")
                    notifyStatus(progress = false, success = false)
                    sessionResponse.close()
                    return Result.retry()
                }
            } catch (e: Exception) {
                errorNotification(R.string.notifications_backup_error_session_request_error)
                if (e !is UnknownHostException && e !is SocketTimeoutException) {
                    CrashesHelper.logError(e, "Create session exception")
                }
                notifyStatus(progress = false, success = false)
                return Result.retry()
            }
            if (sessionResponse.body == null) {
                errorNotification(R.string.notifications_backup_error_session_response_error)
                CrashesHelper.logError(sessionResponse, "Create session body null")
                notifyStatus(progress = false, success = false)
                sessionResponse.close()
                return Result.retry()
            }
            val sessionStringResponse = sessionResponse.body!!.readString()
            sessionResponse.close()
            val uploadSession: UploadSession = json.decodeFromString(sessionStringResponse)
            val bytes = prepareDatabaseBackup()
            //Uploading data by SESSION_PART_SIZE
            var position = 0
            var sendErrorCount = 0
            val partsRequests = StringBuilder()
            while (position < bytes!!.size) {
                val endPosition = min(position + SESSION_PART_SIZE, bytes.size)
                val part = Arrays.copyOfRange(bytes, position, endPosition)
                val rangeHeader = "bytes " + position + "-" + (endPosition - 1) + "/" + bytes.size
                partsRequests
                        .append("Content-Length=").append(part.size)
                        .append(";")
                        .append("Content-Range=").append(rangeHeader)
                        .append("\r\n")
                val partRequest = Request.Builder()
                        .url(uploadSession.uploadUrl)
                        .addHeader("Authorization", "bearer ${token.accessToken}")
                        .addHeader("Content-Length", part.size.toString())
                        .addHeader("Content-Range", rangeHeader)
                        .put(part.toRequestBody("application/x-binary".toMediaType()))
                        .build()
                var partResponse: Response
                try {
                    partResponse = client.newCall(partRequest).await()
                } catch (e: SocketTimeoutException) {
                    ++sendErrorCount
                    return if (sendErrorCount >= 4) {
                        errorNotification(R.string.notifications_backup_error_send_part_request_error)
                        val properties = mutableMapOf(
                                "Source" to "Send part timeout exception",
                                "bytesTransferred" to e.bytesTransferred.toString()
                        )
                        CrashesHelper.logError(e, properties, null)
                        notifyStatus(progress = false, success = false)
                        removeSession(client, uploadSession.uploadUrl, token.accessToken)
                        Result.retry()
                    } else {
                        continue
                    }
                } catch (e: Exception) {
                    ++sendErrorCount
                    return if (sendErrorCount >= 4) {
                        errorNotification(R.string.notifications_backup_error_send_part_request_error)
                        removeSession(client, uploadSession.uploadUrl, token.accessToken)
                        if (e !is UnknownHostException && e !is ConnectException) {
                            val properties = hashMapOf("Source" to "Send part io exception")
                            CrashesHelper.logError(e, properties)
                        }
                        notifyStatus(progress = false, success = false)
                        removeSession(client, uploadSession.uploadUrl, token.accessToken)
                        Result.retry()
                    } else {
                        continue
                    }
                }
                if (!partResponse.isSuccessful && partResponse.code != 416) {
                    ++sendErrorCount
                    if (partResponse.code == 507) {
                        errorNotification(R.string.notifications_backup_error_no_free_space)
                    } else {
                        if (sendErrorCount < 4) {
                            position = if (position < bytes.size) {
                                max(0, position - SESSION_PART_SIZE)
                            } else {
                                ceil(bytes.size / SESSION_PART_SIZE.toDouble()).toInt() * SESSION_PART_SIZE
                            }
                            continue
                        }
                        errorNotification(R.string.notifications_backup_error_send_part_response_error)
                        CrashesHelper.logError(partResponse, "Send part error error", ErrorAttachmentLog.attachmentWithText(partsRequests.toString(), "Parts requests.txt"))
                    }
                    removeSession(client, uploadSession.uploadUrl, token.accessToken)
                    notifyStatus(progress = false, success = false)
                    partResponse.close()
                    return Result.retry()
                } else {
                    var info: UploadProgress?
                    if (partResponse.code == 416) {
                        val infoRequest = Request.Builder()
                                .url(uploadSession.uploadUrl)
                                .addHeader("Authorization", "bearer ${token.accessToken}")
                                .addHeader("Content-Length", part.size.toString())
                                .addHeader("Content-Range", rangeHeader)
                                .get()
                                .build()
                        val infoResponse: Response = client.newCall(infoRequest).await()
                        val bodyString = infoResponse.body!!.readString()
                        if (bodyString.isBlank()) {
                            info = null
                            CrashesHelper.logError(infoResponse, "UploadProgress.read")
                        } else {
                            info = json.decodeFromString(bodyString)
                        }
                        infoResponse.close()
                    } else {
                        sendErrorCount = 0
                        info = json.decodeFromString(partResponse.body!!.readString())
                    }
                    partResponse.close()

                    if (info == null) {
                        errorNotification(R.string.notifications_backup_error_session_info_error)
                        notifyStatus(progress = false, success = false)
                        return Result.retry()
                    }

                    if (info.nextExpectedRanges.isEmpty()) {
                        position += SESSION_PART_SIZE
                    } else {
                        val chunks = info.nextExpectedRanges[0].split("-".toRegex()).map {
                            it.toIntOrNull() ?: -1
                        }
                        position = chunks[0]
                    }
                    progressNotification(position, bytes.size)
                }
            }


//        Request uploadRequest = new Request.Builder()
//                .url("https://api.onedrive.com/v1.0/drive/root:/MoneyWallet/Backup/" + filename + ":/content")
//                .addHeader("Authorization", "bearer ${token.accessToken}")
//                .put(RequestBody.create(MediaType.get("application/x-binary"), prepareDatabaseBackup()))
//                .build();
//        try {
//            Response uploadResponse = client.newCall(uploadRequest).execute();
//            if (uploadResponse.code() != 201 || uploadResponse.body() == null) {
//                builder
//                        .setContentText("Error while uploading file")
//                        .setProgress(0, 0, false);
//                notificationManager.notify(notificationId, builder.build());
//        notifyStatus(false, false);
//                return Result.retry();
//            }
//        } catch (Exception e) {
//            CrashesHelper.logError(e, "BackupWorker.doWork");
//            builder
//                    .setContentText("Error sending uploading request")
//                    .setProgress(0, 0, false);
//            notificationManager.notify(notificationId, builder.build());
//        notifyStatus(false, false);
//            return Result.retry();
//        }
            finishNotification(filename, bytes.size)
            notifyStatus(progress = false, success = true)
            return Result.success(resultData)
        } catch (exception: Throwable) {
            if (exception !is CancellationException) {
                CrashesHelper.logError(exception, "BackupWorker.exception")
                builder!!
                    .setContentText("Unknown error: ${exception.message}")
                    .setProgress(0, 0, false)
                    .setOngoing(false)
                    .setOnlyAlertOnce(false)
                    .setAutoCancel(true)
                notificationManager!!.notify(notificationId, builder!!.build())
            } else {
                builder!!
                    .setProgress(0, 0, false)
                    .setOngoing(false)
                    .setOnlyAlertOnce(false)
                    .setAutoCancel(true)
                notificationManager!!.notify(notificationId, builder!!.build())
            }
            notifyStatus(progress = false, success = true)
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
            val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun prepareDatabaseBackup(): ByteArray? {
        val database = MoneyWalletDatabase.createInstance(applicationContext)
        PreferencesHelper.backupValues(applicationContext, database.optionDao)
        database.openHelper.writableDatabase.execSQL("VACUUM;")
        database.close()
        val `is`: InputStream
        var data: ByteArray? = null
        try {
            `is` = FileInputStream(applicationContext.getDatabasePath("moneywallet.sqlite"))
            data = encrypt(`is`)
            `is`.close()
        } catch (e: Exception) {
            CrashesHelper.logError(e, "BackupWorker.prepareDatabaseBackup")
        }
        return data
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
                .setContentText(applicationContext.getString(R.string.notifications_backup_done_status, size / (1024 * 1024).toFloat(), filename))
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
        builder!!
                .setContentText(getString(messageId))
                .setProgress(0, 0, false)
                .setOngoing(true)
                .setOnlyAlertOnce(false)
                .setAutoCancel(false)
                .addAction(0,
                        getString(R.string.notifications_backup_signin),
                        PendingIntent.getActivity(
                                applicationContext,
                                Date().time.toInt(),
                                Intent(applicationContext, MainActivity::class.java).apply { putExtra(MainActivity.SHARED_DATA_SIGN_IN, true) },
                                PendingIntent.FLAG_UPDATE_CURRENT
                        )
                )
        notificationManager!!.notify(notificationId, builder!!.build())
    }

    private fun removeSession(client: OkHttpClient, url: String, accessToken: String) {
        val request = Request.Builder()
                .url(url)
                .addHeader("Authorization", "bearer $accessToken")
                .delete()
                .build()
        try {
            client.newCall(request).execute()
        } catch (e: Exception) {
            CrashesHelper.logError(e, "Remove session exception")
            Log.e(TAG, "removeSession error", e)
        }
    }

    companion object {
        const val JOB_UNIQUE_NAME = "autoBackup"
        private const val CHANNEL_ID = "database_backup_channel"
        private const val SESSION_PART_SIZE = 327680
        private val TAG = BackupWorker::class.java.simpleName
    }
}
