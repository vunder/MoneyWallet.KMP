package ru.alexeystarchikov.moneywallet

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.util.*

abstract class BasicCoroutineWorker(context: Context, workerParams: WorkerParameters) :
    CoroutineWorker(context, workerParams) {
    private val job = Job()
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
        name = prefsName,
        produceMigrations = { context -> listOf(SharedPreferencesMigration(context, prefsName)) },
        scope = CoroutineScope(Dispatchers.Default + job)
    )

    private val prefsName: String
        get() = this::class.java.simpleName

    protected val resultData: Data
        get() = Data.Builder()
            .putLong(LAST_EXECUTED_TIME, Calendar.getInstance(Locale.getDefault()).timeInMillis)
            .build()

    protected val resultDataBuilder: Data.Builder
        get() = Data.Builder()
            .putLong(LAST_EXECUTED_TIME, Calendar.getInstance(Locale.getDefault()).timeInMillis)

    protected suspend fun notifyStatus(progress: Boolean, success: Boolean) {
        applicationContext.dataStore.edit {
            it[longPreferencesKey(LAST_EXECUTED_TIME)] =
                Calendar.getInstance(Locale.getDefault()).timeInMillis
            it[booleanPreferencesKey(IS_PROGRESS)] = progress
            it[booleanPreferencesKey(IS_SUCCESS)] = success
        }
        if (!progress)
            job.complete()
    }

    protected fun getString(stringId: Int, vararg formatArgs: Any): String =
        applicationContext.getString(stringId, *formatArgs)

    protected fun createNotificationBuilder(channelId: String): Notification.Builder =
        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(applicationContext, channelId)
        else Notification.Builder(applicationContext))
            .setSmallIcon(R.drawable.ic_stat_tile)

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

    companion object {
        const val LAST_EXECUTED_TIME = "last_executed_time"
        const val IS_PROGRESS = "is_progress"
        const val IS_SUCCESS = "is_success"

        suspend fun getResults(dataStore: DataStore<Preferences>): Triple<Long, Boolean, Boolean> {
            val preferences = dataStore.data.first()
            return Triple(
                preferences[longPreferencesKey(LAST_EXECUTED_TIME)] ?: -1,
                preferences[booleanPreferencesKey(IS_PROGRESS)] ?: false,
                preferences[booleanPreferencesKey(IS_SUCCESS)] ?: false
            )
        }
    }
}
