package ru.alexeystarchikov.moneywallet

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import ru.alexeystarchikov.moneywallet.domain.WorkerStorageRepository
import java.text.SimpleDateFormat
import java.util.*
import kotlin.reflect.typeOf

abstract class BasicCoroutineWorker(context: Context, workerParams: WorkerParameters) :
    CoroutineWorker(context, workerParams) {

    private val prefsName: String
        get() = this::class.java.simpleName
    private val debugLog = mutableListOf<String>()
    private val sdf = SimpleDateFormat("dd.MM.yyyy HH:mm:ss:SSS", Locale.getDefault())
    private var startTime: Long? = null
    private var endTime: Long? = null
    private var success: Boolean? = null
    protected val serializedData = mutableMapOf<String, String>()

    protected val resultData: Data
        get() = resultDataBuilder
            .build()

    protected open val resultDataBuilder: Data.Builder
        get() = Data.Builder()
            .putLong(
                WorkerStorageRepository.LAST_EXECUTED_TIME,
                Calendar.getInstance(Locale.getDefault()).timeInMillis
            )
            .putStringArray(WorkerStorageRepository.DEBUG_LOG, debugLog.toTypedArray())
            .putString(WorkerStorageRepository.DEBUG_LOG + ".string", debugLog.joinToString("\n"))
            .apply {
                serializedData.forEach { putString(it.key, it.value) }
                startTime?.let { putLong(START_TIME, it) }
                endTime?.let { putLong(END_TIME, it) }
                success?.let { putBoolean(WorkerStorageRepository.IS_SUCCESS, it) }
            }

    protected suspend fun notifyStatus(
        storage: WorkerStorageRepository,
        progress: Boolean,
        success: Boolean
    ) {
        if (progress && startTime == null)
            startTime = Calendar.getInstance(Locale.getDefault()).timeInMillis
        if (!progress && endTime == null)
            endTime = Calendar.getInstance(Locale.getDefault()).timeInMillis
        this.success = success
        storage.setStatus(
            applicationContext,
            prefsName,
            progress,
            success,
            debugLog
        )
    }

    protected fun getString(stringId: Int, vararg formatArgs: Any): String =
        applicationContext.getString(stringId, *formatArgs)

    protected fun createNotificationBuilder(channelId: String, groupId: String = ""): Notification.Builder {
        val builder = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(applicationContext, channelId)
        else
            Notification.Builder(applicationContext))
        if (groupId.isNotBlank())
            builder.setGroup(groupId)

        builder
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setColor(0x1BA0E1)

        return builder
    }

    protected fun createNotificationAction(
        iconId: Int,
        buttonText: Int,
        intent: PendingIntent
    ): Notification.Action {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Notification.Action.Builder(
                Icon.createWithResource(applicationContext, iconId),
                getString(buttonText),
                intent
            ).build()
        } else {
            Notification.Action(
                iconId,
                getString(buttonText),
                intent
            )
        }
    }

    protected fun log(message: String) {
        if (message.isBlank())
            return

        debugLog.add("[${sdf.format(Date())}] $message")
        Log.d(this.javaClass.simpleName, message)
    }

    @Suppress("EXPERIMENTAL_API_USAGE_ERROR", "UNCHECKED_CAST")
    protected inline fun <reified T : Any> saveData(key: String, data: T) {
        serializedData[key] = Json.encodeToString(serializer(typeOf<T>()) as KSerializer<T>, data)
    }

    companion object {
        const val START_TIME = "start_time"
        const val END_TIME = "end_time"
    }
}
