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
import androidx.core.net.toUri
import androidx.room.RoomRawQuery
import androidx.work.BackoffPolicy
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.format.char
import kotlinx.datetime.minus
import ru.alexeystarchikov.moneywallet.BasicCoroutineWorker
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.worklog.LaunchType
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.models.worklog.Worklog
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import kotlin.uuid.Uuid

class DatabaseMaintenanceWorker(
    context: Context,
    workerParams: WorkerParameters,
    wdb: WorkDatabase,
    private val moneyWalletDatabase: MoneyWalletDatabase,
    private val dashboardStorage: DashboardTotalsStorage,
    private val widgetHelper: WidgetHelper
) : BasicCoroutineWorker(context, workerParams, wdb) {
    private val localDateFormat = LocalDateTime.Format {
        year()
        char('-')
        monthNumber()
        char('-')
        dayOfMonth()
        char(' ')
        hour()
        char(':')
        minute()
        char(':')
        second()
    }

    private val notificationId = Random.nextInt()

    override fun getLaunchType(): LaunchType {
        return if (inputData.getBoolean(
                IS_MANUAL_LAUNCH,
                false
            )
        ) LaunchType.Manual else LaunchType.Periodical
    }

    override suspend fun processWork(wdb: WorkDatabase, work: Work): Result {
        //Creating notification
        createNotificationChannel()
        var hasError = false
        try {
            integrityCheck(wdb, work)
        } catch (e: Throwable) {
            if (e !is CancellationException)
                CrashesHelper.logError(e, "DatabaseMaintenanceWorker")
            hasError = true
            finishWithError(wdb, work, "db-maintenance.integrity", e)
        }
        moneyWalletDatabase.runInTransaction {
            try {
                checkCategoriesFullName()
                checkProjectsFullName()
                hasError = checkAccount() > 0
                hasError = checkSplitsSum() > 0 || hasError
                hasError = checkTransfers() > 0 || hasError
                hasError = checkTransactionAccount() > 0 || hasError
                hasError = checkScheduledTransactionAccount() > 0 || hasError
                checkBudgetCategoriesDuplicates()
                checkIdUpperCase()
                checkEmptyCurrencyRateDate()
                checkMainCurrencyRate()
                hasError = checkTransactionLocationDuplications() > 0 || hasError
            } catch (e: Throwable) {
                if (e !is CancellationException)
                    CrashesHelper.logError(e, "DatabaseMaintenanceWorker")
                hasError = true
                finishWithError(wdb, work, "db-maintenance", e)
            }
        }
        if (!hasError) {
            finishWithSuccess(wdb, work, "db-maintenance", "DB is OK")
            if (inputData.getBoolean(IS_MANUAL_LAUNCH, false)
                && !inputData.getBoolean(SUPPRESS_SUCCESS_NOTIFICATION, false)
            )
                notifySuccessCheck()
        }
        return Result.success(resultData)
    }

    private fun createNotificationChannel() {
        val name = getString(R.string.notifications_database_check_channel_name)
        val descriptionText =
            getString(R.string.notifications_database_check_channel_description)
        val importance = NotificationManager.IMPORTANCE_HIGH
        val channel = NotificationChannel(CHANNEL_ID, name, importance)
        channel.setShowBadge(false)
        channel.description = descriptionText
        // Register the channel with the system
        val notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    private suspend fun integrityCheck(wdb: WorkDatabase, work: Work) {
        var checkResult = moneyWalletDatabase.serviceDao.integrityCheck()
        if (checkResult.lowercase() != "ok") {
            wdb.worklogDao.add(
                Worklog(
                    id = Uuid.new(),
                    parentId = work.id,
                    name = "db-maintenance.integrity.check-result",
                    value = checkResult
                )
            )
        }
        if (checkResult.lowercase().contains("wrong # of entries in index")) {
            notifyAboutReindexOperation()
            moneyWalletDatabase.serviceDao.reindex()
            checkResult = moneyWalletDatabase.serviceDao.integrityCheck()
        }

        if (checkResult.lowercase() == "ok")
            return

        if (checkResult.isBlank()) {
            checkResult = moneyWalletDatabase.serviceDao.quickCheck()
            if (checkResult.isBlank() || checkResult.lowercase() == "ok")
                return
        }
        throw Exception("Integrity check: $checkResult")
    }

    private suspend fun checkCategoriesFullName() {
        val sql = """WITH RECURSIVE
category_tree(Id, Name, FullName_calculated, FullName, Level) AS (
SELECT Category.CategoryID, Category.Name, Category.Name, Category.Name, 0 from Category WHERE ParentCategoryCategoryID is null
    UNION ALL
    SELECT Category.CategoryID, Category.Name, category_tree.FullName_calculated || ":" || Category.Name, Category.FullName, category_tree.level+1
      FROM Category JOIN category_tree ON Category.ParentCategoryCategoryID=category_tree.id WHERE LEVEL<99
)
SELECT Id, FullName_calculated AS FullName from category_tree where category_tree.FullName_calculated!=category_tree.FullName"""
        moneyWalletDatabase.categoryDao.query(RoomRawQuery(sql)).forEach { item ->
            val category = moneyWalletDatabase.categoryDao.getFlow(item.id).first()!!
            category.fullName = item.fullName
            moneyWalletDatabase.categoryDao.update(category)
        }
    }

    private suspend fun checkProjectsFullName() {
        val sql = """WITH RECURSIVE
project_tree(Id, Name, FullName_calculated, FullName, Level) AS (
SELECT Project.ProjectID, Project.Name, Project.Name, Project.Name, 0 from Project WHERE ParentProjectProjectID is null
    UNION ALL
    SELECT Project.ProjectID, Project.Name, project_tree.FullName_calculated || ":" || Project.Name, Project.FullName, project_tree.level+1
      FROM Project JOIN project_tree ON Project.ParentProjectProjectID=project_tree.id WHERE LEVEL<99
)
SELECT Id, FullName_calculated AS FullName from project_tree where project_tree.FullName_calculated!=project_tree.FullName"""
        moneyWalletDatabase.projectDao.query(RoomRawQuery(sql)).forEach { item ->
            val project = moneyWalletDatabase.projectDao.get(item.id)!!
            project.fullName = item.fullName
            moneyWalletDatabase.projectDao.update(project)
        }
    }

    private suspend fun checkAccount(): Int {
        var errorCount = 0
        moneyWalletDatabase.accountDao.query(
            RoomRawQuery(
                "SELECT a.AccountID AS AccountID, a.Name AS Name FROM `Account` a " +
                        "LEFT JOIN Currency c ON c.CurrencyID=a.CurrencyCurrencyID " +
                        "WHERE c.CurrencyID IS NULL"
            )
        ).forEach { item ->
            notifyWrongAccountWithoutCurrency(
                item.id,
                item.name
            )
            ++errorCount
        }
        return errorCount
    }

    private suspend fun checkSplitsSum(): Int {
        var errorCount = 0
        val notificationManager = NotificationManagerCompat.from(applicationContext)
        moneyWalletDatabase.serviceDao.querySplitSumData().forEach { item ->
            val activityIntent = Intent(
                Intent.ACTION_VIEW,
                "mwapp://${TransactionEditScreen.EditorScreen.edit(item.transactionId)}".toUri()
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

            if (ActivityCompat.checkSelfPermission(
                    applicationContext,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                val builder = createNotificationBuilder(CHANNEL_ID)
                    .setContentTitle(getString(R.string.notifications_database_check_splits_title))
                    .setAutoCancel(true)
                    .setStyle(
                        Notification.BigTextStyle()
                            .setSummaryText(getString(R.string.notifications_database_check_splits_message))
                            .bigText(
                                applicationContext.getString(
                                    R.string.notifications_database_check_splits_message_details,
                                    item.splitSum,
                                    item.transactionAmount
                                )
                            )
                    )
                    .setContentIntent(contentIntent)
                notificationManager.notify(id.hashCode(), builder.build())
            }
            ++errorCount
        }
        return errorCount
    }

    private suspend fun checkTransfers(): Int {
        var errorCount = 0
        moneyWalletDatabase.transactionDao.getTransactions(
            RoomRawQuery(
                "SELECT t.* FROM `Transaction` t " +
                        "LEFT JOIN `Transaction` ot ON ot.TransactionID=t.OtherTransactionTransactionID " +
                        "WHERE t.OtherTransactionTransactionID IS NOT NULL AND ot.TransactionID IS NULL"
            )
        ).forEach { item ->
            notifyWrongTransfer(
                item,
                moneyWalletDatabase.currencyDao.getForAccount(item.accountId) ?: Currency.UNKNOWN
            )
            ++errorCount
        }
        return errorCount
    }

    private suspend fun checkTransactionAccount(): Int {
        var errorCount = 0
        val mainCurrency = moneyWalletDatabase.currencyDao.mainCurrency().first()
        moneyWalletDatabase.transactionDao.getTransactions(
            RoomRawQuery(
                "SELECT t.* FROM `Transaction` t " +
                        "LEFT JOIN Account a ON a.AccountID=t.AccountAccountID " +
                        "WHERE a.AccountID IS NULL"
            )
        ).forEach { item ->
            notifyWrongTransactionAccount(item, mainCurrency.digits)
            ++errorCount
        }
        return errorCount
    }

    private suspend fun checkScheduledTransactionAccount(): Int {
        var errorCount = 0
        val mainCurrency = moneyWalletDatabase.currencyDao.mainCurrency().first()
        moneyWalletDatabase.scheduledTransactionDao.query(
            RoomRawQuery(
                "SELECT t.* FROM `ScheduledTransaction` t " +
                        "LEFT JOIN Account a ON a.AccountID=t.AccountAccountID " +
                        "WHERE a.AccountID IS NULL"
            )
        ).forEach { item ->
            notifyWrongScheduledTransactionAccount(item, mainCurrency.digits)
            ++errorCount
        }
        return errorCount
    }

    private suspend fun checkIdUpperCase() {
        val tables = moneyWalletDatabase.serviceDao.getTables()
        tables.forEach { table ->
            moneyWalletDatabase.serviceDao.getColumns(table.name)
                .firstOrNull { it.type == "TEXT" && it.isPK }?.let { pk ->
                    val hasLowerIds = moneyWalletDatabase.serviceDao.exec(
                        RoomRawQuery("SELECT COUNT(*) FROM `${table.name}` WHERE UPPER(${pk.name}) != ${pk.name}")
                    ) > 0
                    if (hasLowerIds)
                        moneyWalletDatabase.serviceDao.exec(
                            RoomRawQuery(
                                "UPDATE `${table.name}` SET ${pk.name}=UPPER(${pk.name}) WHERE UPPER(${pk.name}) != ${pk.name}"
                            )
                        )
                }
        }
    }

    private suspend fun checkEmptyCurrencyRateDate() {
        moneyWalletDatabase.serviceDao.getRatesWithEmptyDates().forEach {
            // Getting latest currency rate
            var cal = currentLocalDateTime().apply {
                date.minus(1, DateTimeUnit.DAY).atTime(time)
            }
            moneyWalletDatabase.serviceDao.getRateWithLatestDate(it.id).firstOrNull()?.let { r ->
                if (r.date != null)
                    cal = r.date!!
            }
            // add one second
            cal =
                cal.date.atTime(LocalTime.fromMillisecondOfDay(cal.time.toMillisecondOfDay() + 1000))
            it.date = cal
            moneyWalletDatabase.currencyRateDao.update(it)
        }
    }

    /**
     * Main currency must have only rate with value "1.0"
     * Main currency must have only one value with "1.0"
     */
    private suspend fun checkMainCurrencyRate() {
        val mainCurrency = moneyWalletDatabase.currencyDao.main()
        if (mainCurrency != null) {
            val wrongRates = mutableListOf<CurrencyRate>()
            val mainCurrencyRates = mutableListOf<CurrencyRate>()
            moneyWalletDatabase.currencyRateDao.rates(mainCurrency.id)
                .forEach { currencyRate ->
                    if ((currencyRate.rate!! - 1) > 1e-6)
                        wrongRates.add(currencyRate)
                    else
                        mainCurrencyRates.add(currencyRate)
                }
            val ratesToRemove = mainCurrencyRates.drop(1).union(wrongRates)
            ratesToRemove.forEach {
                moneyWalletDatabase.currencyRateDao.remove(it)
            }
            if (ratesToRemove.isNotEmpty()) {
                dashboardStorage.reset()
                widgetHelper.updateAllWidgets()
            }
        }
    }

    /**
     * Transaction locations might get duplicates
     */
    private suspend fun checkTransactionLocationDuplications(): Int {
        var removed = 0
        moneyWalletDatabase.serviceDao.getTransactionLocationDuplicates().forEach {
            moneyWalletDatabase.serviceDao.deleteTransactionLocation(it)
            ++removed
        }
        if (removed > 0)
            notifyTransactionLocations(removed)
        return removed
    }

    private fun notifyWrongAccountWithoutCurrency(id: Uuid, name: String) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val deepLinkIntent = Intent(
            Intent.ACTION_VIEW,
            "mwapp://account-details/${id.asString()}".toUri(),
//            applicationContext,
//            MainActivity::class.java
        )
        // Using different requestCode to avoid the same intent for all notifications
        // Other way - set different action for activityIntent
        // https://medium.com/@krossovochkin/android-notifications-overview-and-pitfalls-517d1118ec83
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            id.hashCode(),
            deepLinkIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = createNotificationBuilder(CHANNEL_ID)
            .setContentTitle(getString(R.string.notifications_database_check_account_title))
            .setAutoCancel(true)
            .setStyle(
                Notification.BigTextStyle()
                    .setSummaryText(getString(R.string.notifications_database_check_account_message))
                    .bigText(
                        applicationContext.getString(
                            R.string.notifications_database_check_account_message_details,
                            name
                        )
                    )
            )
            .setContentIntent(contentIntent)
        val notificationManager = NotificationManagerCompat.from(applicationContext)
        notificationManager.notify(id.hashCode(), builder.build())
    }

    private fun notifyWrongTransfer(transaction: Transaction, currency: Currency) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val activityIntent = Intent(
            Intent.ACTION_VIEW,
            "mwapp://${TransactionEditScreen.EditorScreen.edit(transaction.id)}".toUri()
        )
        // Using different requestCode to avoid the same intent for all notifications
        // Other way - set different action for activityIntent
        // https://medium.com/@krossovochkin/android-notifications-overview-and-pitfalls-517d1118ec83
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            transaction.id.hashCode(),
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = createNotificationBuilder(CHANNEL_ID)
            .setContentTitle(getString(R.string.notifications_database_check_transfer_title))
            .setAutoCancel(true)
            .setStyle(
                Notification.BigTextStyle()
                    .setSummaryText(getString(R.string.notifications_database_check_transfer_message))
                    .bigText(
                        applicationContext.getString(
                            R.string.notifications_database_check_transfer_message_details,
                            SimpleDateFormat(
                                "dd.MM.yyyy",
                                Locale.getDefault()
                            ).format(transaction.date),
                            currency.amountToText(transaction.amount)
                        )
                    )
            )
            .setContentIntent(contentIntent)
        val notificationManager = NotificationManagerCompat.from(applicationContext)
        notificationManager.notify(transaction.id.hashCode(), builder.build())
    }

    private fun notifyWrongTransactionAccount(
        transaction: Transaction,
        digits: Int
    ) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val activityIntent = Intent(
            Intent.ACTION_VIEW,
            "mwapp://${TransactionEditScreen.EditorScreen.edit(transaction.id)}".toUri()
        )
        // Using different requestCode to avoid the same intent for all notifications
        // Other way - set different action for activityIntent
        // https://medium.com/@krossovochkin/android-notifications-overview-and-pitfalls-517d1118ec83
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            transaction.id.hashCode(),
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = createNotificationBuilder(CHANNEL_ID)
            .setContentTitle(getString(R.string.notifications_database_check_transaction_account_title))
            .setAutoCancel(true)
            .setStyle(
                Notification.BigTextStyle()
                    .setSummaryText(getString(R.string.notifications_database_check_transaction_account_message))
                    .bigText(
                        applicationContext.getString(
                            R.string.notifications_database_check_transaction_account_message_details,
                            localDateFormat.format(transaction.date),
                            NumberFormat.getInstance().format(
                                transaction.amount.setScale(digits, RoundingMode.HALF_EVEN)
                                    .toDouble()
                            )
                        )
                    )
            )
            .setContentIntent(contentIntent)
        val notificationManager = NotificationManagerCompat.from(applicationContext)
        notificationManager.notify(transaction.id.hashCode(), builder.build())
    }

    private fun notifyWrongScheduledTransactionAccount(
        transaction: ScheduledTransaction,
        digits: Int
    ) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val browserIntent = Intent(
            Intent.ACTION_VIEW,
            "mwapp://${TransactionEditScreen.EditorScreen.editSchedule(transaction.id)}".toUri()
        ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        // Using different requestCode to avoid the same intent for all notifications
        // Other way - set different action for activityIntent
        // https://medium.com/@krossovochkin/android-notifications-overview-and-pitfalls-517d1118ec83
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            transaction.id.hashCode(),
            browserIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = createNotificationBuilder(CHANNEL_ID)
            .setContentTitle(getString(R.string.notifications_database_check_scheduled_transaction_account_title))
            .setAutoCancel(true)
            .setStyle(
                Notification.BigTextStyle()
                    .setSummaryText(getString(R.string.notifications_database_check_scheduled_transaction_account_message))
                    .bigText(
                        applicationContext.getString(
                            R.string.notifications_database_check_scheduled_transaction_account_message_details,
                            localDateFormat.format(transaction.nextPayDate),
                            NumberFormat.getInstance().format(
                                transaction.amount.setScale(digits, RoundingMode.HALF_EVEN)
                                    .toDouble()
                            )
                        )
                    )
            )
            .setContentIntent(contentIntent)
        val notificationManager = NotificationManagerCompat.from(applicationContext)
        notificationManager.notify(transaction.id.hashCode(), builder.build())
    }

    private fun notifyTransactionLocations(count: Int) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val builder = createNotificationBuilder(CHANNEL_ID)
            .setContentTitle(getString(R.string.notifications_database_check_transaction_location_duplication_title))
            .setContentText(
                getString(
                    R.string.notifications_database_check_transaction_location_duplication_message,
                    count
                )
            )
            .setAutoCancel(true)
        val notificationManager = NotificationManagerCompat.from(applicationContext)
        notificationManager.notify(notificationId, builder.build())
    }

    private suspend fun checkBudgetCategoriesDuplicates() {
        moneyWalletDatabase.serviceDao.getBudgetCategoryDuplicates().forEach { item ->
            moneyWalletDatabase.serviceDao.deleteBudgetCategory(
                item.id,
                item.categoryId,
                item.budgetId
            )
        }
    }

    private fun notifySuccessCheck() {
        val notificationManager = NotificationManagerCompat.from(applicationContext)
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationManager.cancel(notificationId)
            return
        }

        val builder = createNotificationBuilder(CHANNEL_ID)
            .setContentTitle(getString(R.string.notifications_database_check_channel_name))
            .setContentText(getString(R.string.notifications_database_check_no_error))
            .setAutoCancel(true)
        notificationManager.notify(notificationId, builder.build())
    }

    private fun notifyAboutReindexOperation() {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        )
            return

        val notificationManager = NotificationManagerCompat.from(applicationContext)
        val builder = createNotificationBuilder(CHANNEL_ID)
            .setContentTitle(getString(R.string.notifications_database_check_channel_name))
            .setContentText(getString(R.string.notifications_database_check_no_error))
            .setAutoCancel(true)
        notificationManager.notify(id.hashCode(), builder.build())
    }

    companion object {
        private const val JOB_UNIQUE_NAME = "DatabaseMaintenance"
        private const val IS_MANUAL_LAUNCH = "IS_MANUAL_LAUNCH"
        private const val SUPPRESS_SUCCESS_NOTIFICATION = "SUPPRESS_SUCCESS_NOTIFICATION"
        const val CHANNEL_ID = "splits_sum_check_channel"

        fun runPeriodically(context: Context) {
            var policy = ExistingPeriodicWorkPolicy.KEEP
            try {
                val info = WorkManager.getInstance(context)
                    .getWorkInfosForUniqueWork(JOB_UNIQUE_NAME).get()
                if (info.isEmpty() || info.last().state.isFinished) {
                    policy = ExistingPeriodicWorkPolicy.KEEP
                } else if (info[0].state == WorkInfo.State.ENQUEUED) {
                    return
                }
            } catch (ignored: ExecutionException) {
                policy = ExistingPeriodicWorkPolicy.UPDATE
            } catch (ignored: InterruptedException) {
                policy = ExistingPeriodicWorkPolicy.UPDATE
            }
            val now = Calendar.getInstance(Locale.getDefault())
            val calendar = Calendar.getInstance(Locale.getDefault())
            calendar.resetTime()
            calendar[Calendar.HOUR_OF_DAY] = 12
            if (now.after(calendar)) calendar.add(Calendar.DATE, 1)
            val scheduleRequest =
                PeriodicWorkRequest.Builder(
                    DatabaseMaintenanceWorker::class.java,
                    2,
                    TimeUnit.DAYS
                )
                    .setInitialDelay(
                        calendar.timeInMillis - now.timeInMillis,
                        TimeUnit.MILLISECONDS
                    )
                    .setBackoffCriteria(
                        BackoffPolicy.EXPONENTIAL,
                        PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS,
                        TimeUnit.MILLISECONDS
                    )
                    .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                JOB_UNIQUE_NAME,
                policy,
                scheduleRequest
            )
        }

        fun runManually(context: Context, suppressNotification: Boolean = false) {
            val inputData = Data.Builder()
                .putBoolean(IS_MANUAL_LAUNCH, true)
                .putBoolean(SUPPRESS_SUCCESS_NOTIFICATION, suppressNotification)
                .build()
            val request = OneTimeWorkRequest.Builder(DatabaseMaintenanceWorker::class.java)
                .setInputData(inputData)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "$JOB_UNIQUE_NAME.ONCE",
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                request
            )
        }

        fun cancelPeriodically(context: Context) =
            WorkManager.getInstance(context).cancelUniqueWork(JOB_UNIQUE_NAME)
    }
}
