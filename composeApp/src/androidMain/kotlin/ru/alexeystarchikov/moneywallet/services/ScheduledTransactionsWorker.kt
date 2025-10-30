package ru.alexeystarchikov.moneywallet.services

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.TaskStackBuilder
import androidx.core.net.toUri
import androidx.work.BackoffPolicy
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toJavaLocalTime
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.BasicCoroutineWorker
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.domain.CalculateInterestUseCase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.execute
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.roundBy
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.worklog.LaunchType
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.models.worklog.Worklog
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlin.uuid.Uuid

class ScheduledTransactionsWorker(
    context: Context,
    workerParams: WorkerParameters,
    wdb: IWorkDatabase,
    private val database: MoneyWalletDatabase,
    private val calculateInterestUseCase: CalculateInterestUseCase,
    private val memoProcessor: MemoProcessor,
    private val widgetHelper: WidgetHelper
) : BasicCoroutineWorker(context, workerParams, wdb) {
    enum class State {
        Execute,
        Today,
        Expired
    }

    private val notificationId = Random.nextInt()

    private val minDateTime = LocalDateTime(1900, 1, 1, 0, 0)

    override suspend fun canDoWork(lastWork: Work?): Boolean {
        val hour = currentLocalDateTime().hour
        return hour in 8..22
    }

    override fun getLaunchType(): LaunchType = LaunchType.Periodical

    override suspend fun processWork(wdb: IWorkDatabase, work: Work): Result {
        setProgress(resultData)
        createNotificationChannel()
        processAutoExecution(database)
        processAccountInterestExecution(database)
        val lastRun = wdb.workDao.getLastRun(this::class.simpleName ?: "")
        val notificationShowed =
            processScheduleNotifications(
                database,
                lastRun ?: minDateTime
            )
        if (notificationShowed)
            wdb.worklogDao.add(
                Worklog(
                    id = Uuid.new(),
                    parentId = work.id,
                    name = "notifiedLast",
                    value = lastRun.toString()
                )
            )
        finishWithSuccess(wdb, work, "schedule", notificationShowed.toString())
        return Result.success(resultData)
    }

    private suspend fun processAutoExecution(database: MoneyWalletDatabase) {
        // Shifting to one day ahead to get rid of time o day comparison
        val tomorrow = currentLocalDateTime().date
            .plus(1, DateTimeUnit.DAY)
            .atTime(0, 0)
        val schedules = database.scheduledTransactionDao.getSchedule()
        for (scheduledTransaction in schedules) {
            if (scheduledTransaction.nextPayDate > tomorrow || !scheduledTransaction.isExecuteAutomatically)
                continue

            val id = scheduledTransaction.execute(database, memoProcessor, automatically = true)
            val transactionNotification =
                ModelFactory.toNotification(database, database.transactionDao.get(id))!!
            GlobalBus.post(TransactionNotificationPair(null, transactionNotification))
            notifyAutoExecutedTransaction(id, database)
        }
    }

    private suspend fun notifyAutoExecutedTransaction(id: Uuid, database: MoneyWalletDatabase) {
        val transaction = database.transactionDao.get(id)
        val currency =
            database.currencyDao.getForAccount(transaction!!.accountId) ?: Currency.UNKNOWN
        val activityIntent = Intent(
            Intent.ACTION_VIEW,
            "mwapp://${TransactionEditScreen.EditorScreen.edit(id)}".toUri()
        )
        // Using different requestCode to avoid the same intent for all notifications
        // Other way - set different action for activityIntent
        // https://medium.com/@krossovochkin/android-notifications-overview-and-pitfalls-517d1118ec83
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            id.hashCode(),
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = createNotificationBuilder(CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setContentTitle(getString(R.string.notifications_schedule_execution_title))
            .setAutoCancel(true)
            .setContentText(
                applicationContext.getString(
                    R.string.notifications_schedule_execution_message,
                    currency.amountToText(transaction.amount)
                )
            )
            .setContentIntent(contentIntent)
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        )
            NotificationManagerCompat.from(applicationContext)
                .notify(id.hashCode(), builder.build())
    }

    private suspend fun processAccountInterestExecution(database: MoneyWalletDatabase) {
        val schedules = database.scheduledTransactionDao.getAccountInterestSchedule()
        for (scheduledTransaction in schedules) {
            val account = database.accountDao.get(scheduledTransaction.accountId) ?: Account.UNKNOWN
            // Interest payment
            val interestRate =
                AccountHelper.getValue(account.additionalInfo, Account.INTEREST_RATE_INFO, .0)
            val prevDate = scheduledTransaction.nextPayDate.date.minus(1, DateTimeUnit.MONTH)
            val interest = calculateInterestUseCase(
                scheduledTransaction.accountId,
                interestRate,
                prevDate,
                scheduledTransaction.nextPayDate.date.plus(1, DateTimeUnit.DAY)
            )
            val currency = database.currencyDao.getForAccount(scheduledTransaction.accountId)
                ?: Currency.UNKNOWN
            val scheduleToExecute = scheduledTransaction.copy(
                amount = interest.roundBy(currency.digits),
                memo = applicationContext.getString(
                    R.string.notifications_schedule_interest_memo,
                    interestRate
                )
            )
            val id = scheduleToExecute.execute(
                database,
                memoProcessor,
                automatically = true,
                mutator = { it.date = scheduleToExecute.nextPayDate }
            )
            val interestTransaction = database.transactionDao.get(id)!!
            val transactionNotification =
                ModelFactory.toNotification(database, interestTransaction)!!
            GlobalBus.post(TransactionNotificationPair(null, transactionNotification))
            // Tax payment
            val incomeTax =
                AccountHelper.getValue(account.additionalInfo, Account.INCOME_TAX, .0)
            if (abs(incomeTax) > 1e-6) {
                val taxesTransaction = TransactionFactory
                    .fromScheduledTransaction(scheduledTransaction, database, memoProcessor)
                    .copy(
                        date = interestTransaction.date.date
                            .atTime(
                                LocalTime.fromSecondOfDay(
                                    interestTransaction.date.time.toSecondOfDay() + 1
                                )
                            ),
                        amount = interest.abs().negate()
                            .multiply(BigDecimal.fromDouble(incomeTax / 100.0))
                            .roundBy(currency.digits),
                        memo = applicationContext.getString(
                            R.string.notifications_schedule_interest_tax_memo,
                            incomeTax
                        )
                    ).apply {
                        this.id = Uuid.new()
                    }
                database.transactionDao.add(taxesTransaction)
                val taxesTransactionNotification =
                    ModelFactory.toNotification(database, taxesTransaction)!!
                GlobalBus.post(TransactionNotificationPair(null, taxesTransactionNotification))
            }

            notifyAutoExecutedInterestTransaction(id, database)
        }
        if (schedules.isNotEmpty()) {
            widgetHelper.updateAllWidgets(updateAccounts = true)
        }
    }

    private suspend fun notifyAutoExecutedInterestTransaction(
        id: Uuid,
        database: MoneyWalletDatabase
    ) {
        val transaction = database.transactionDao.get(id)
        val currency =
            database.currencyDao.getForAccount(transaction!!.accountId) ?: Currency.UNKNOWN
        val activityIntent = Intent(
            Intent.ACTION_VIEW,
            "mwapp://${TransactionEditScreen.EditorScreen.edit(id)}".toUri()
        )
        // Using different requestCode to avoid the same intent for all notifications
        // Other way - set different action for activityIntent
        // https://medium.com/@krossovochkin/android-notifications-overview-and-pitfalls-517d1118ec83
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            id.hashCode(),
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = createNotificationBuilder(CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setContentTitle(getString(R.string.notifications_schedule_interest_title))
            .setAutoCancel(true)
            .setContentText(
                applicationContext.getString(
                    R.string.notifications_schedule_interest_message,
                    currency.amountToText(transaction.amount)
                )
            )
            .setContentIntent(contentIntent)
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        )
            NotificationManagerCompat.from(applicationContext)
                .notify(id.hashCode(), builder.build())
    }

    /**
     * @return True if some notification was issued
     */
    private suspend fun processScheduleNotifications(
        database: MoneyWalletDatabase,
        lastRun: LocalDateTime
    ): Boolean {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        )
            return false

        // Do not process when time is not good
        if (!isTimeForScheduledNotification(1, 0, 0, currentLocalDateTime(), lastRun))
            return false

        val now = currentLocalDateTime()
        val today = now.date.atTime(0, 0)

        // Shifting to one day ahead to get rid of time o day comparison
        val tomorrow = now.date.plus(1, DateTimeUnit.DAY).atTime(0, 0)

        // Shifting to two days ahead to get rid of time o day comparison
        val futureDate = tomorrow.date.plus(2, DateTimeUnit.DAY).atTime(0, 0)

        val todayLocal = currentLocalDateTime().date

        val schedules =
            database.scheduledTransactionDao.getSchedule().filter { it.nextPayDate < futureDate }
        var expiredCount = 0
        var executeCount = 0
        var todayCount = 0
        val messages = HashMap<String, MutableList<String>>()
        val titles = mutableListOf<String>()
        for (schedule in schedules) {
            val state = when {
                schedule.nextPayDate > tomorrow -> State.Execute
                schedule.nextPayDate > today -> State.Today
                else -> State.Expired
            }

            when (state) {
                State.Expired ->
                    // Expired transaction
                    ++expiredCount

                State.Today ->
                    // Today's transaction
                    ++todayCount

                State.Execute ->
                    ++executeCount
            }

            val currency =
                database.currencyDao.getForAccount(schedule.accountId) ?: Currency.UNKNOWN
            //
            val days = todayLocal.daysUntil(schedule.nextPayDate.date)
            //
            val title = when {
                days < -2 ->
                    // %d days expired
                    getString(R.string.notifications_schedule_reminder_days_ago, abs(days))

                days == -2 ->
                    getString(R.string.notifications_schedule_reminder_day_before_yesterday)

                days == -1 ->
                    getString(R.string.notifications_schedule_reminder_yesterday)

                days == 0 ->
                    getString(R.string.notifications_schedule_reminder_today)

                days == 1 ->
                    getString(R.string.notifications_schedule_reminder_tomorrow)

                days == 2 ->
                    getString(R.string.notifications_schedule_reminder_day_after_tomorrow)

                else ->
                    getString(R.string.notifications_schedule_reminder_days_later, days)
            }
            val amount = currency.amountToText(schedule.amount)
            var list = messages[title]
            if (list == null) {
                list = mutableListOf()
                titles.add(title)
                messages[title] = list
            }
            list.add(amount)
        }
        if (isTimeForScheduledNotification(
                expiredCount,
                executeCount,
                todayCount,
                now,
                lastRun
            ) && messages.isNotEmpty()
        ) {
            val info = ArrayList<String>()
            if (expiredCount > 0) {
                info.add(
                    applicationContext.getString(
                        R.string.notifications_schedule_reminder_expired_count,
                        expiredCount
                    )
                )
            }
            if (todayCount > 0) {
                info.add(
                    applicationContext.getString(
                        R.string.notifications_schedule_reminder_today_count,
                        todayCount
                    )
                )
            }
            if (executeCount > 0) {
                info.add(
                    applicationContext.getString(
                        R.string.notifications_schedule_reminder_execute_count,
                        executeCount
                    )
                )
            }
            // Create an Intent for the activity you want to start
            val resultIntent = Intent(Intent.ACTION_VIEW).apply {
                setData("mwapp://main/schedule".toUri())
                setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            // Create the TaskStackBuilder and add the intent, which inflates the back stack
            val stackBuilder = TaskStackBuilder.create(applicationContext)
            stackBuilder.addNextIntentWithParentStack(resultIntent)
            // Get the PendingIntent containing the entire back stack
            val resultPendingIntent =
                stackBuilder.getPendingIntent(
                    0,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

            val summary = titles.joinToString("; ") { "$it ${messages[it]!!.joinToString(", ")}" }
            val builder = createNotificationBuilder(CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_tile)
                .setContentTitle(getString(R.string.notifications_schedule_reminder_title))
                .setAutoCancel(true)
                .setContentText(summary)
                .setSubText(info.joinToString(", "))
                .setContentIntent(resultPendingIntent)
                .setStyle(
                    Notification.BigTextStyle()
                        .bigText(summary)
                )
            NotificationManagerCompat.from(applicationContext)
                .notify(notificationId, builder.build())
            return true
        }

        return false
    }

    private fun createNotificationChannel() {
        val name = getString(R.string.notifications_schedule_execution_channel_name)
        val descriptionText =
            getString(R.string.notifications_schedule_execution_channel_description)
        val importance = NotificationManager.IMPORTANCE_DEFAULT
        val channel = NotificationChannel(CHANNEL_ID, name, importance)
        channel.setShowBadge(false)
        channel.description = descriptionText
        // Register the channel with the system
        val notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    private fun isTimeForScheduledNotification(
        expired: Int,
        execute: Int,
        today: Int,
        currentDateTime: LocalDateTime,
        lastRunDateTime: LocalDateTime
    ): Boolean {
        val currentHour = currentDateTime.hour
        if (expired + execute + today < 0 || currentHour < 8 || currentHour > 21)
            return false

        if (lastRunDateTime != minDateTime
            && lastRunDateTime.time.toJavaLocalTime()
                .plusHours(1) > currentDateTime.time.toJavaLocalTime()
            && isTheBestForScheduledNotification(expired, execute, today, lastRunDateTime)
        ) {
            //Last time there was notification
            return false
        } else if (isTheBestForScheduledNotification(expired, execute, today, currentDateTime)) {
            //Now fits is half-hour around necessary hour values
            return true
        } else if (lastRunDateTime != minDateTime
            && isNecessaryForScheduledNotification(expired, execute, today, currentDateTime)
            && isNecessaryForScheduledNotification(expired, execute, today, lastRunDateTime)
            && lastRunDateTime.time.toJavaLocalTime()
                .plusHours(1) > currentDateTime.time.toJavaLocalTime()
        ) //No execution last time, no execution right now, but both times are around necessary hour value
        {
            return true
        }
        return false
    }

    private fun isTheBestForScheduledNotification(
        expired: Int,
        execute: Int,
        today: Int,
        date: LocalDateTime
    ): Boolean {
        val hours = date.hour + date.minute / 60.0
        val limit = 0.5 //30 minutes interval

        return when {
            expired > 0 ->
                //9:00, 12:00, 15:00, 18:00, 21:00
                abs(hours - 9) < limit
                        || abs(hours - 12) < limit
                        || abs(hours - 15) < limit
                        || abs(hours - 18) < limit
                        || abs(hours - 21) < limit

            today > 0 ->
                //12:00, 18:00
                abs(hours - 12) < limit || abs(hours - 18) < limit

            execute > 0 ->
                //12:00
                abs(hours - 12) < limit

            else -> false
        }
    }

    private fun isNecessaryForScheduledNotification(
        expired: Int,
        execute: Int,
        today: Int,
        date: LocalDateTime
    ): Boolean {
        // Getting hours rounding by 30 minutes
        //   18:30 -> 19:00
        //   19:29 -> 19:00
        val hours =
            (date.hour + date.minute / 60.0).roundToInt()

        return when {
            expired > 0 ->
                //9:00, 12:00, 15:00, 18:00, 21:00
                hours == 9 || hours == 12 || hours == 15 || hours == 18 || hours == 21

            today > 0 ->
                //12:00, 15:00, 18:00
                hours == 12 || hours == 18

            execute > 0 ->
                //12:00
                hours == 12

            else -> false
        }
    }

    companion object {
        private const val JOB_UNIQUE_NAME = "ScheduledTransactions"
        private const val JOB_TAG = "ScheduledTransactions_NotificationsTag"
        const val CHANNEL_ID = "schedule_execution_channel"

        fun runPeriodically(context: Context) {
            var policy = ExistingPeriodicWorkPolicy.KEEP
            try {
                val info = WorkManager.getInstance(context)
                    .getWorkInfosForUniqueWork(JOB_UNIQUE_NAME).get()
                if (info.any { it.tags.contains(JOB_TAG) }) {
                    //Works with tag will use KEEP strategy
                    if (info.isEmpty() || info.last().state.isFinished) {
                        policy = ExistingPeriodicWorkPolicy.KEEP
                    } else if (info[0].state == WorkInfo.State.ENQUEUED) {
                        return
                    }
                } else {
                    policy = ExistingPeriodicWorkPolicy.UPDATE
                }
            } catch (ignored: ExecutionException) {
                policy = ExistingPeriodicWorkPolicy.UPDATE
            } catch (ignored: InterruptedException) {
                policy = ExistingPeriodicWorkPolicy.UPDATE
            }
            val now = Calendar.getInstance(Locale.getDefault())
            val dueDate = Calendar.getInstance(Locale.getDefault()).apply {
                this[Calendar.MINUTE] = 0
                this[Calendar.SECOND] = 0
                this[Calendar.MILLISECOND] = 0
                this.add(Calendar.HOUR, 1)
            }
            val scheduleRequest =
                PeriodicWorkRequestBuilder<ScheduledTransactionsWorker>(1, TimeUnit.HOURS)
                    .setInitialDelay(dueDate.timeInMillis - now.timeInMillis, TimeUnit.MILLISECONDS)
                    .setBackoffCriteria(
                        BackoffPolicy.EXPONENTIAL,
                        PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS,
                        TimeUnit.MILLISECONDS
                    )
                    .addTag(JOB_TAG)
                    .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                JOB_UNIQUE_NAME,
                policy,
                scheduleRequest
            )
        }

//        fun cancelPeriodically(context: Context) =
//            WorkManager.getInstance(context).cancelUniqueWork(JOB_UNIQUE_NAME)
    }
}
