package ru.alexeystarchikov.moneywallet

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.models.worklog.LaunchType
import ru.alexeystarchikov.moneywallet.models.worklog.Status
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.models.worklog.Worklog
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

abstract class BasicCoroutineWorker(
    context: Context,
    workerParams: WorkerParameters,
    private val wdb: WorkDatabase
) : CoroutineWorker(context, workerParams) {

    protected val resultData: Data
        get() = resultDataBuilder
            .build()

    protected open val resultDataBuilder: Data.Builder
        get() = Data.Builder()
            .putLong(
                "LAST_EXECUTED_TIME",
                Calendar.getInstance(Locale.getDefault()).timeInMillis
            )
            .putBoolean("IS_SUCCESS", true)

    protected fun getString(stringId: Int, vararg formatArgs: Any): String =
        applicationContext.getString(stringId, *formatArgs)

    protected fun createNotificationBuilder(
        channelId: String,
        groupId: String = ""
    ): Notification.Builder {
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
    ): Notification.Action =
        Notification.Action.Builder(
            Icon.createWithResource(applicationContext, iconId),
            getString(buttonText),
            intent
        ).build()

    protected abstract fun getLaunchType(): LaunchType

    protected open fun canDoWork(lastWork: Work?): Boolean = true

    protected abstract suspend fun processWork(wdb: WorkDatabase, work: Work): Result

    protected fun finishWithError(
        wdb: WorkDatabase,
        work: Work,
        source: String,
        exception: Throwable
    ) {
        if (exception is CancellationException)
            cancelWork(wdb, work)
        else {
            work.apply {
                finishDate = Calendar.getInstance(Locale.getDefault()).time
                status = Status.Failure
            }
            wdb.workDao.update(work)
            wdb.worklogDao.add(
                Worklog(
                    id = UUID.randomUUID(),
                    parentId = work.id,
                    name = "${source}.exception.message",
                    value = exception.message
                )
            )
            wdb.worklogDao.add(
                Worklog(
                    id = UUID.randomUUID(),
                    parentId = work.id,
                    name = "${source}.exception.type",
                    value = exception.javaClass.name
                )
            )
        }
    }

    protected fun cancelWork(
        wdb: WorkDatabase,
        work: Work,
    ) {
        wdb.worklogDao.removeChildren(work.id)
        wdb.workDao.remove(work)
    }

    protected fun finishWithError(
        wdb: WorkDatabase,
        work: Work,
        source: String,
        explanation: String
    ) {
        work.apply {
            finishDate = Calendar.getInstance(Locale.getDefault()).time
            status = Status.Failure
        }
        wdb.workDao.update(work)
        wdb.worklogDao.add(
            Worklog(
                id = UUID.randomUUID(),
                parentId = work.id,
                name = "$source.reason",
                value = explanation
            )
        )
    }

    protected fun finishWithSuccess(
        wdb: WorkDatabase,
        work: Work,
        source: String,
        explanation: String
    ) {
        work.apply {
            finishDate = Calendar.getInstance(Locale.getDefault()).time
            status = Status.Success
        }
        wdb.workDao.update(work)
        wdb.worklogDao.add(
            Worklog(
                id = UUID.randomUUID(),
                parentId = work.id,
                name = "$source.finish",
                value = explanation
            )
        )
    }

    protected open fun onException(e: Throwable) {}

    override suspend fun doWork(): Result {
        val startDate = Calendar.getInstance(Locale.getDefault()).time

        val lastWork = wdb.workDao.lastTaskWorkSingle(this.javaClass.name)

        if (!canDoWork(lastWork))
            return Result.success()

        val work = Work(
            id = UUID.randomUUID(),
            name = this.javaClass.name,
            startDate = startDate,
            type = getLaunchType()
        )
        wdb.workDao.add(work)
        for (kv in inputData.keyValueMap) {
            wdb.worklogDao.add(
                Worklog(
                    id = UUID.randomUUID(),
                    parentId = work.id,
                    name = kv.key,
                    value = kv.value.toString(),
                    type = "inputData"
                )
            )
        }
        if (tags.isNotEmpty())
            wdb.worklogDao.add(
                Worklog(
                    id = UUID.randomUUID(),
                    parentId = work.id,
                    name = "tags",
                    value = tags.joinToString(","),
                    type = "tags"
                )
            )

        val result = try {
            processWork(wdb, work)
        } catch (e: Throwable) {
            if (e !is CancellationException)
                CrashesHelper.logError(e, "BackgroundWorker")
            work.apply {
                finishDate = Calendar.getInstance(Locale.getDefault()).time
                status = Status.Failure
            }
            wdb.workDao.update(work)
            wdb.worklogDao.add(
                Worklog(
                    id = UUID.randomUUID(),
                    parentId = work.id,
                    name = "doWork.exception.message",
                    value = e.message
                )
            )
            wdb.worklogDao.add(
                Worklog(
                    id = UUID.randomUUID(),
                    parentId = work.id,
                    name = "doWork.exception.stackTrace",
                    value = e.stackTraceToString()
                )
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                wdb.worklogDao.add(
                    Worklog(
                        id = UUID.randomUUID(),
                        parentId = work.id,
                        name = "doWork.exception.stopReason",
                        value = stopReason.toString()
                    )
                )
            }

            onException(e)

            Result.failure(resultData)
        }
        return result
    }
}
