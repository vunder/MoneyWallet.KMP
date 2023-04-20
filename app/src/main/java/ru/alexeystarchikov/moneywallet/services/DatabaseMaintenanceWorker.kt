package ru.alexeystarchikov.moneywallet.services

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorker
import androidx.work.*
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import ru.alexeystarchikov.moneywallet.BasicCoroutineWorker
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.worklog.LaunchType
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.random.Random

@HiltWorker
class DatabaseMaintenanceWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    wdb: WorkDatabase
) : BasicCoroutineWorker(context, workerParams, wdb) {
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
        val hasError = DatabaseHelper.DbHelper(
            applicationContext,
            "moneywallet.sqlite",
            null,
            DB_VERSION
        ).use { db ->
            val helper = db.writableDatabase
            var hasError: Boolean
            helper.beginTransaction()
            try {
                checkCategoriesFullName(helper)
                checkProjectsFullName(helper)
                hasError = checkSplitsSum(helper) > 0
                hasError = checkTransfers(helper) > 0 || hasError
                hasError = checkTransactionAccount(helper) > 0 || hasError
                checkBudgetCategoriesDuplicates(helper)
                checkIdUpperCase(helper)
                checkEmptyCurrencyRateDate(db.writableDatabase)
                checkMainCurrencyRate(helper)
                helper.setTransactionSuccessful()
            } catch (e: Throwable) {
                CrashesHelper.logError(e, "DatabaseMaintenanceWorker")
                hasError = true
            } finally {
                helper.endTransaction()
            }
            if (!hasError)
                helper.execSQL("VACUUM;")
            return@use hasError
        }
        finishWithSuccess(wdb, work, "db-maintenance", hasError.toString())
        if (!hasError && inputData.getBoolean(IS_MANUAL_LAUNCH, false)) {
            notifySuccessCheck()
        }
        return Result.success(resultData)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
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
    }

    private fun checkCategoriesFullName(database: SQLiteDatabase) {
        val sql = """WITH RECURSIVE
category_tree(Id, Name, FullName_calculated, FullName, Level) AS (
SELECT Category.CategoryID, Category.Name, Category.Name, Category.Name, 0 from Category WHERE ParentCategoryCategoryID is null
    UNION ALL
    SELECT Category.CategoryID, Category.Name, category_tree.FullName_calculated || ":" || Category.Name, Category.FullName, category_tree.level+1
      FROM Category JOIN category_tree ON Category.ParentCategoryCategoryID=category_tree.id WHERE LEVEL<99
)
select Id, FullName_calculated from category_tree where FullName_calculated!=FullName"""
        database.rawQuery(sql, null).use { cursor ->
            while (cursor.moveToNext()) {
                database.execSQL(
                    "UPDATE Category SET FullName=? WHERE CategoryID=?",
                    arrayOf(cursor.getString(1), cursor.getInt(0))
                )
            }
        }
    }

    private fun checkProjectsFullName(database: SQLiteDatabase) {
        val sql = """WITH RECURSIVE
project_tree(Id, Name, FullName_calculated, FullName, Level) AS (
SELECT Project.ProjectID, Project.Name, Project.Name, Project.Name, 0 from Project WHERE ParentProjectProjectID is null
    UNION ALL
    SELECT Project.ProjectID, Project.Name, project_tree.FullName_calculated || ":" || Project.Name, Project.FullName, project_tree.level+1
      FROM Project JOIN project_tree ON Project.ParentProjectProjectID=project_tree.id WHERE LEVEL<99
)
select Id, FullName_calculated from project_tree where FullName_calculated!=FullName"""
        database.rawQuery(sql, null).use { cursor ->
            while (cursor.moveToNext()) {
                database.execSQL(
                    "UPDATE Project SET FullName=? WHERE ProjectID=?",
                    arrayOf(cursor.getString(1), cursor.getInt(0))
                )
            }
        }
    }

    private fun checkSplitsSum(database: SQLiteDatabase): Int {
        var errorCount = 0
        val notificationManager = NotificationManagerCompat.from(applicationContext)
        database.rawQuery("SELECT (SELECT total(Amount) FROM Split WHERE Split.ParentTransactionTransactionID=`Transaction`.TransactionID) as SplitSum, `Transaction`.TransactionID, `Transaction`.Amount FROM `Transaction` WHERE SplitSum != 0 AND abs(SplitSum - `Transaction`.Amount) > 1e-6", null)
            .use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getUUID(cursor.getColumnIndex("TransactionID"))!!
                    val activityIntent = TransactionActivity.newIntent(applicationContext, id)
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
                            .setSmallIcon(R.drawable.ic_stat_tile)
                            .setContentTitle(getString(R.string.notifications_database_check_splits_title))
                            .setAutoCancel(true)
                            .setStyle(
                                Notification.BigTextStyle()
                                    .setSummaryText(getString(R.string.notifications_database_check_splits_message))
                                    .bigText(
                                        applicationContext.getString(
                                            R.string.notifications_database_check_splits_message_details,
                                            cursor.getDouble(0),
                                            cursor.getDouble(1)
                                        )
                                    )
                            )
                            .setContentIntent(contentIntent)
                        notificationManager.notify(id.hashCode(), builder.build())
                    }
                    ++errorCount
                }
            }
        return errorCount
    }

    private fun checkTransfers(database: SQLiteDatabase): Int {
        var errorCount = 0
        database.rawQuery(
            "SELECT t.TransactionID tid, t.OtherTransactionTransactionID otid FROM `Transaction` t " +
                    "LEFT JOIN `Transaction` ot ON ot.TransactionID=t.OtherTransactionTransactionID " +
                    "WHERE t.OtherTransactionTransactionID IS NOT NULL AND ot.TransactionID IS NULL",
            null
        ).use { cursor ->
            val idColumn: Int
            if (cursor.moveToNext()) {
                idColumn = cursor.getColumnIndex("tid")
                do {
                    database.getTransaction(cursor.getUUID(idColumn)!!)?.let { transaction ->
                        notifyWrongTransfer(
                            transaction,
                            database.getCurrencyForAccount(transaction.accountId)
                        )
                    }
                    ++errorCount
                } while (cursor.moveToNext())
            }
        }
        return errorCount
    }

    private fun checkTransactionAccount(database: SQLiteDatabase): Int {
        var errorCount = 0
        val mainCurrency = database.getMainCurrency()
        database.rawQuery(
            "SELECT a.AccountID aid, t.TransactionID tid FROM `Transaction` t " +
                    "LEFT JOIN Account a ON a.AccountID=t.AccountAccountID " +
                    "WHERE aid IS NULL",
            null
        ).use { cursor ->
            val idColumn: Int
            if (cursor.moveToNext()) {
                idColumn = cursor.getColumnIndex("tid")
                do {
                    database.getTransaction(cursor.getUUID(idColumn)!!)?.let { transaction ->
                        notifyWrongTransactionAccount(transaction, mainCurrency.digits)
                    }
                    ++errorCount
                } while (cursor.moveToNext())
            }
        }
        return errorCount
    }

    private fun checkIdUpperCase(database: SQLiteDatabase) {
        val tablesNames =
            database.rawQuery("SELECT tbl_name FROM sqlite_master WHERE sql IS NOT NULL AND type='table'", null)
                .use { cursor ->
                    val list = ArrayList<String>()
                    while (cursor.moveToNext())
                        list.add(cursor.getString(0))
                    return@use list
                }
        tablesNames
            .forEach { tableName ->
                database.rawQuery("pragma table_info(`${tableName}`)", null).use { cursor ->
                    var columnName = ""
                    val nameIndex = cursor.getColumnIndex("name")
                    val typeIndex = cursor.getColumnIndex("type")
                    val pkIndex = cursor.getColumnIndex("pk")
                    while (cursor.moveToNext()) {
                        if (cursor.getString(typeIndex) == "TEXT" && cursor.getInt(pkIndex) == 1) {
                            columnName = cursor.getString(nameIndex)
                            break
                        }
                    }
                    if (columnName.isNotBlank()) {
                        val hasLowerIds =
                            database.rawQuery("SELECT COUNT(*) FROM `${tableName}` WHERE UPPER($columnName) != $columnName", null)
                                .use { it.moveToNext() && it.getInt(0) > 0 }
                        if (hasLowerIds)
                            database.execSQL("UPDATE `${tableName}` SET $columnName=UPPER($columnName) WHERE UPPER($columnName) != $columnName")
                    }
                }
            }
    }

    private fun checkEmptyCurrencyRateDate(database: SQLiteDatabase) {
        val values = ArrayList<Pair<UUID, UUID>>()
        database.rawQuery("SELECT RateID, ParentCurrencyCurrencyID FROM CurrencyRate WHERE Date='0001-01-01 00:00:00'", null)
            .use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getUUID(0) ?: continue
                    val cid = cursor.getUUID(1) ?: continue
                    values.add(Pair(id, cid))
                }
            }
        values.forEach {
            // Getting latest currency rate
            val cal = Calendar.getInstance(Locale.getDefault())
            cal.add(Calendar.DATE, -1)
            database.rawQuery(
                "SELECT Date FROM CurrencyRate WHERE ParentCurrencyCurrencyID=? AND Date!='0001-01-01 00:00:00' ORDER BY Date DESC LIMIT 1",
                arrayOf(it.second.asString())
            ).use { cursor ->
                if (cursor.moveToNext()) {
                    cal.time = DateTypeConverter.toDate(cursor.getString(0))
                }
            }
            cal.add(Calendar.SECOND, 1)
            database.execSQL(
                "UPDATE CurrencyRate SET Date=? WHERE RateID=?",
                arrayOf(DateTypeConverter.toString(cal.time), it.first.asString())
            )
        }
    }

    /**
     * Main currency must have only rate with value "1.0"
     * Main currency must have only one value with "1.0"
     */
    private fun checkMainCurrencyRate(database: SQLiteDatabase) {
        val currencyId = database.rawQuery("SELECT CurrencyID FROM Currency WHERE IsMain=1", null)
            .use { cursor ->
                if (cursor.moveToNext())
                    cursor.getString(0)
                else
                    ""
            }
        if (!currencyId.isNullOrBlank()) {
            val wrongRates = mutableListOf<String>()
            val mainCurrencyRates = mutableListOf<String>()
            database.rawQuery(
                "SELECT RateID, Rate FROM CurrencyRate WHERE ParentCurrencyCurrencyID=?",
                arrayOf(currencyId.uppercase())
            )
                .use { cursor ->
                    while (cursor.moveToNext()) {
                        if (abs(cursor.getDouble(1) - 1) > 1e-6)
                            wrongRates.add(cursor.getString(0))
                        else
                            mainCurrencyRates.add(cursor.getString(0))
                    }
                }
            val ratesToRemove = mainCurrencyRates.drop(1).union(wrongRates).map { "'$it'" }
            database.execSQL(
                "DELETE FROM CurrencyRate WHERE RateID IN (${ratesToRemove.joinToString(", ")})"
            )
            if (ratesToRemove.isNotEmpty()) {
                PreferencesHelper.resetDashboard(applicationContext)
                WidgetHelper.updateAllWidgets(applicationContext)
            }
        }
    }

    private fun notifyWrongTransfer(transaction: Transaction, currency: Currency) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val activityIntent = TransactionActivity.newIntent(applicationContext, transaction.id)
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
            .setSmallIcon(R.drawable.ic_stat_tile)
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

    private fun notifyWrongTransactionAccount(transaction: Transaction, digits: Int) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val activityIntent = TransactionActivity.newIntent(applicationContext, transaction.id)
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
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setContentTitle(getString(R.string.notifications_database_check_transaction_account_title))
            .setAutoCancel(true)
            .setStyle(
                Notification.BigTextStyle()
                    .setSummaryText(getString(R.string.notifications_database_check_transaction_account_message))
                    .bigText(
                        applicationContext.getString(
                            R.string.notifications_database_check_transaction_account_message_details,
                            SimpleDateFormat(
                                "dd.MM.yyyy",
                                Locale.getDefault()
                            ).format(transaction.date),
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

    private fun checkBudgetCategoriesDuplicates(database: SQLiteDatabase) {
        database.rawQuery(
            "SELECT min(BudgetCategoryID) as ID, CategoryCategoryID, ParentBudgetBudgetID, COUNT(*) as cnt FROM BudgetCategory GROUP BY ParentBudgetBudgetID, CategoryCategoryID HAVING cnt > 1",
            null)
            .use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getUUID(cursor.getColumnIndex("ID"))!!
                    val categoryId = cursor.getUUID(cursor.getColumnIndex("CategoryCategoryID"))!!
                    val budgetId = cursor.getUUID(cursor.getColumnIndex("ParentBudgetBudgetID"))!!
                    database.execSQL(
                        "DELETE FROM BudgetCategory WHERE BudgetCategoryID<>? AND CategoryCategoryID=? AND ParentBudgetBudgetID=?",
                        arrayOf<Any>(id.asString(), categoryId.asString(), budgetId.asString())
                    )
                }
            }
    }

    private fun SQLiteDatabase.getMainCurrency() =
        this.rawQuery("SELECT CurrencyID, Name, IsoCode, Suffix, IsPrefix, Digits, IsMain FROM Currency WHERE IsMain=1", null).use {
            it.moveToNext()
            it.readCurrency()
    }

    private fun SQLiteDatabase.getCurrencyForAccount(accountId: UUID) =
        this.rawQuery(
            """ SELECT
                    Currency.CurrencyID,
                    Currency.Name,
                    Currency.IsoCode,
                    Currency.Suffix,
                    Currency.IsPrefix,
                    Currency.Digits,
                    Currency.IsMain
                FROM Currency
                INNER JOIN Account ON Account.CurrencyCurrencyID=Currency.CurrencyID
                WHERE Account.AccountID=?""".trimMargin(),
            arrayOf(accountId.asString())).use {
            it.moveToNext()
            it.readCurrency()
    }

    private fun Cursor.readCurrency() =
        Currency(
            getUUID(0) ?: emptyGuid(),
            getString(1),
            getString(2),
            getString(3),
            getInt(4) == 1,
            getInt(5),
            getInt(6) == 1
        )

    private fun SQLiteDatabase.getTransaction(id: UUID) =
        this.rawQuery(
            """ SELECT
                TransactionID,
                ReceiverReceiverID,
                Date,
                AccountAccountID,
                Amount,
                CategoryCategoryID,
                ProjectProjectID,
                IsConfirmed,
                Number,
                Memo,
                Contact,
                OtherTransactionTransactionID
                FROM `Transaction`
                WHERE
                    TransactionId=?""".trimMargin(),
            arrayOf(id.asString())).use {
            if (!it.moveToNext())
                return@use null
            return@use Transaction(
                it.getUUID(0) ?: emptyGuid(),
                it.getUUID(1),
                DateTypeConverter.toDate(it.getString(2)),
                it.getUUID(3) ?: emptyGuid(),
                BigDecimal.valueOf(it.getDouble(4)),
                it.getUUID(5),
                it.getUUID(6),
                it.getInt(7) == 1,
                it.getString(8),
                it.getString(9),
                it.getString(10),
                it.getUUID(11)
            )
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
            .setSmallIcon(R.drawable.ic_stat_tile)
            .setContentTitle(getString(R.string.notifications_database_check_channel_name))
            .setContentText(getString(R.string.notifications_database_check_no_error))
            .setAutoCancel(true)
        notificationManager.notify(notificationId, builder.build())
    }

    companion object {
        private const val JOB_UNIQUE_NAME = "DatabaseMaintenance"
        private const val IS_MANUAL_LAUNCH = "IS_MANUAL_LAUNCH"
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

        fun runManually(context: Context) {
            val inputData = Data.Builder()
                .putBoolean(IS_MANUAL_LAUNCH, true)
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
    }
}
