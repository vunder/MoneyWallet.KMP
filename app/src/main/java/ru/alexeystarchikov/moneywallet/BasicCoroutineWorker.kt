package ru.alexeystarchikov.moneywallet

import android.app.Notification
import android.content.Context
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collect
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

    companion object {
        const val LAST_EXECUTED_TIME = "last_executed_time"
        const val IS_PROGRESS = "is_progress"
        const val IS_SUCCESS = "is_success"

        suspend fun getResults(dataStore: DataStore<Preferences>, scope: CoroutineScope /*= CoroutineScope(Dispatchers.Default + Job())*/): Triple<Long, Boolean, Boolean> {
            val dataChannel = Channel<Triple<Long, Boolean, Boolean>>()
            scope.launch {
                dataStore.data
                    .collect {
                        dataChannel.send(
                            Triple(
                                it[longPreferencesKey(LAST_EXECUTED_TIME)] ?: -1,
                                it[booleanPreferencesKey(IS_PROGRESS)] ?: false,
                                it[booleanPreferencesKey(IS_SUCCESS)] ?: false
                            )
                        )
                        this.cancel()
                    }
            }
            return dataChannel.receive()
        }
    }
}
