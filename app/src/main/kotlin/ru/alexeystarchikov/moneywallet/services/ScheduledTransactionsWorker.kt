package ru.alexeystarchikov.moneywallet.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.text.TextUtils
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.TaskStackBuilder
import androidx.work.Data
import androidx.work.Worker
import androidx.work.WorkerParameters
import ru.alexeystarchikov.moneywallet.Cloud.Models.TransactionModel.Companion.toTransactionModel
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase.Companion.createInstance
import ru.alexeystarchikov.moneywallet.MainActivity
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory.toNotification
import ru.alexeystarchikov.moneywallet.services.SharedDataService.Companion.saveToCache
import ru.alexeystarchikov.moneywallet.TransactionActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.helpers.*
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutionException

class ScheduledTransactionsWorker(context: Context, workerParams: WorkerParameters) : Worker(context, workerParams) {
    override fun doWork(): Result {
        notifyStatus(true)
        try {
            setProgressAsync(resultData).get()
        } catch (e: ExecutionException) {
            CrashesHelper.logError(e, "ScheduledTransactionsWorker.doWork.setProgressAsync.get")
        } catch (e: InterruptedException) {
            CrashesHelper.logError(e, "ScheduledTransactionsWorker.doWork.setProgressAsync.get")
        }
        createNotificationChannel()
        val database = createInstance(applicationContext)
        processAutoExecution(database)
        processScheduleNotifications(database)
        database.close()
        notifyStatus(false)
        return Result.success(resultData)
    }

    private fun processAutoExecution(database: MoneyWalletDatabase) {
        val calendar = Calendar.getInstance(Locale.getDefault())
        DateTimeHelper.resetTime(calendar)
        calendar.add(Calendar.DATE, 1) // Shifting to one day ahead to get rid of time o day comparison
        val tomorrow = calendar.time
        var executed = false
        val schedules = database.scheduledTransactionDao.schedule
        for (scheduledTransaction in schedules) {
            if (tomorrow.before(scheduledTransaction.nextPayDate) || !scheduledTransaction.isExecuteAutomatically) continue
            executed = true
            val id = ScheduledTransactionHelper.executeScheduledTransaction(applicationContext, database, scheduledTransaction)
            if (OneDriveClientWrapper.isSyncEnabled(applicationContext)) {
                val newTransaction = toTransactionModel(toNotification(database, database.transactionDao[id])!!)
                saveToCache(applicationContext, null, newTransaction)
            }
            notifyAutoExecutedTransaction(id, database)
        }
        if (executed) {
            PreferencesHelper.resetReview(applicationContext)
        }
    }

    private fun notifyAutoExecutedTransaction(id: Int, database: MoneyWalletDatabase) {
        val transaction = database.transactionDao[id]
        val currency = database.currencyDao.getForAccount(transaction!!.accountId)
        val activityIntent = newIntent(applicationContext, id)
        // Using different requestCode to avoid the same intent for all notifications
        // Other way - set different action for activityIntent
        // https://medium.com/@krossovochkin/android-notifications-overview-and-pitfalls-517d1118ec83
        val contentIntent = PendingIntent.getActivity(applicationContext, id, activityIntent, PendingIntent.FLAG_UPDATE_CURRENT)
        @Suppress("DEPRECATION")
        val builder = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(applicationContext, CHANNEL_ID) else Notification.Builder(applicationContext))
                .setSmallIcon(R.drawable.ic_stat_tile)
                .setContentTitle(getString(R.string.notifications_schedule_execution_title))
                .setAutoCancel(true)
                .setContentText(applicationContext.getString(R.string.notifications_schedule_execution_message, currency.amountToText(transaction.amount)))
                .setContentIntent(contentIntent)
        NotificationManagerCompat.from(applicationContext).notify(id, builder.build())
    }

    private fun processScheduleNotifications(database: MoneyWalletDatabase) {
        val calendar = Calendar.getInstance(Locale.getDefault())
        DateTimeHelper.resetTime(calendar)
        val today = calendar.time
        calendar.add(Calendar.DATE, 1) // Shifting to one day ahead to get rid of time o day comparison
        val tomorrow = calendar.time
        calendar.add(Calendar.DATE, -2) // Shifting two days to get "yesterday"
        val yesterday = calendar.time
        val schedules = database.scheduledTransactionDao.schedule
        var expiredCount = 0
        var executeCount = 0
        val messages: MutableList<String?> = ArrayList()
        val sdf = SimpleDateFormat("dd.MM", Locale.getDefault())
        for ((_, _, _, accountId, amount, _, _, _, _, _, _, _, _, _, _, nextPayDate) in schedules) {
            if (tomorrow.before(nextPayDate)) continue
            if (today.before(nextPayDate)) {
                // Today's transaction
                ++executeCount
            } else {
                // Expired transaction
                ++expiredCount
            }
            val currency = database.currencyDao.getForAccount(accountId)
            messages.add(String.format(
                    "%s %s",
                    if (yesterday.before(nextPayDate) && today.after(nextPayDate)) getString(R.string.notifications_schedule_reminder_yesterday) else sdf.format(nextPayDate),
                    currency.amountToText(amount)
            ))
        }
        if (messages.isNotEmpty()) {
            val info: MutableList<String?> = ArrayList()
            if (expiredCount > 0) {
                info.add(applicationContext.getString(R.string.notifications_schedule_reminder_expired_count, expiredCount))
            }
            if (executeCount > 0) {
                info.add(applicationContext.getString(R.string.notifications_schedule_reminder_today_count, executeCount))
            }
            // Create an Intent for the activity you want to start
            val resultIntent = Intent(applicationContext, MainActivity::class.java).apply {
                putExtra(MainActivity.SELECTED_TAB_ID, 2)
            }
            // Create the TaskStackBuilder and add the intent, which inflates the back stack
            val stackBuilder = TaskStackBuilder.create(applicationContext)
            stackBuilder.addNextIntentWithParentStack(resultIntent)
            // Get the PendingIntent containing the entire back stack
            val resultPendingIntent = stackBuilder.getPendingIntent(0, PendingIntent.FLAG_UPDATE_CURRENT)
            @Suppress("DEPRECATION")
            val builder = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(applicationContext, CHANNEL_ID) else Notification.Builder(applicationContext))
                    .setSmallIcon(R.drawable.ic_stat_tile)
                    .setContentTitle(getString(R.string.notifications_schedule_reminder_title))
                    .setAutoCancel(true)
                    .setContentText(TextUtils.join(", ", messages))
                    .setSubText(TextUtils.join(", ", info))
                    .setContentIntent(resultPendingIntent)
            NotificationManagerCompat.from(applicationContext).notify(0, builder.build())
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = getString(R.string.notifications_schedule_execution_channel_name)
            val descriptionText = getString(R.string.notifications_schedule_execution_channel_description)
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, name, importance)
            channel.setShowBadge(false)
            channel.description = descriptionText
            // Register the channel with the system
            val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun getString(stringId: Int): String {
        return applicationContext.getString(stringId)
    }

    private val resultData: Data
        get() = Data.Builder()
                .putLong(LAST_EXECUTED_TIME, Calendar.getInstance(Locale.getDefault()).timeInMillis)
                .build()

    private fun notifyStatus(progress: Boolean) {
        val preferences = applicationContext.getSharedPreferences(this.javaClass.simpleName, Context.MODE_PRIVATE)
        preferences.edit()
                .putLong(LAST_EXECUTED_TIME, Calendar.getInstance(Locale.getDefault()).timeInMillis)
                .putBoolean(IS_PROGRESS, progress)
                .putBoolean(IS_SUCCESS, true)
                .apply()
    }

    companion object {
        const val JOB_UNIQUE_NAME = "ScheduledTransactions"
        private const val CHANNEL_ID = "schedule_execution_channel"
        private const val LAST_EXECUTED_TIME = "last_executed_time"
        private const val IS_PROGRESS = "is_progress"
        private const val IS_SUCCESS = "is_success"
    }

    init {
        AppLanguageHelper.changeLanguage(context)
    }
}
