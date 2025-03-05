package ru.alexeystarchikov.moneywallet.services

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.sqlite.db.SupportSQLiteDatabase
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
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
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
import kotlin.math.abs
import kotlin.random.Random
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class DatabaseMaintenanceWorker(
    context: Context,
    workerParams: WorkerParameters,
    wdb: WorkDatabase,
    private val moneyWalletDatabase: MoneyWalletDatabase,
    private val dashboardStorage: DashboardTotalsStorage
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
        val helper = moneyWalletDatabase.openHelper.writableDatabase
        var hasError: Boolean
        try {
            integrityCheck(helper, wdb, work)
        } catch (e: Throwable) {
            if (e !is CancellationException)
                CrashesHelper.logError(e, "DatabaseMaintenanceWorker")
            hasError = true
            finishWithError(wdb, work, "db-maintenance.integrity", e)
        }
        helper.beginTransaction()
        try {
            checkCategoriesFullName(helper)
            checkProjectsFullName(helper)
            hasError = checkAccount(moneyWalletDatabase) > 0
            hasError = checkSplitsSum(helper) > 0 || hasError
            hasError = checkTransfers(moneyWalletDatabase) > 0 || hasError
            hasError = checkTransactionAccount(moneyWalletDatabase) > 0 || hasError
            hasError = checkScheduledTransactionAccount(moneyWalletDatabase) > 0 || hasError
            checkBudgetCategoriesDuplicates(helper)
            checkIdUpperCase(helper)
            checkEmptyCurrencyRateDate(helper)
            checkMainCurrencyRate(helper)
            hasError = checkTransactionLocationDuplications(helper) > 0 || hasError
            if (helper.inTransaction())
                helper.setTransactionSuccessful()
        } catch (e: Throwable) {
            if (e !is CancellationException)
                CrashesHelper.logError(e, "DatabaseMaintenanceWorker")
            hasError = true
            finishWithError(wdb, work, "db-maintenance", e)
        } finally {
            if (helper.inTransaction())
                helper.endTransaction()
        }
        if (!hasError) {
            if (!helper.inTransaction())
                helper.execSQL("VACUUM;")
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

    private fun integrityCheck(helper: SupportSQLiteDatabase, wdb: WorkDatabase, work: Work) {
        var checkResult = helper.query("PRAGMA integrity_check;").use { cursor ->
            cursor.moveToNext()
            cursor.getString(0)
        }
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
            helper.execSQL("REINDEX")
            checkResult = helper.query("PRAGMA integrity_check;").use { cursor ->
                cursor.moveToNext()
                cursor.getString(0)
            }
        }

        if (checkResult.lowercase() == "ok")
            return

        if (checkResult.isBlank()) {
            checkResult = helper.query("PRAGMA quick_check;").use { cursor ->
                cursor.moveToNext()
                cursor.getString(0)
            }
            if (checkResult.isBlank() || checkResult.lowercase() == "ok")
                return
        }
        throw Exception("Integrity check: $checkResult")
    }

    private fun checkCategoriesFullName(database: SupportSQLiteDatabase) {
        val sql = """WITH RECURSIVE
category_tree(Id, Name, FullName_calculated, FullName, Level) AS (
SELECT Category.CategoryID, Category.Name, Category.Name, Category.Name, 0 from Category WHERE ParentCategoryCategoryID is null
    UNION ALL
    SELECT Category.CategoryID, Category.Name, category_tree.FullName_calculated || ":" || Category.Name, Category.FullName, category_tree.level+1
      FROM Category JOIN category_tree ON Category.ParentCategoryCategoryID=category_tree.id WHERE LEVEL<99
)
select Id, FullName_calculated from category_tree where FullName_calculated!=FullName"""
        database.query(sql).use { cursor ->
            while (cursor.moveToNext()) {
                database.execSQL(
                    "UPDATE Category SET FullName=? WHERE CategoryID=?",
                    arrayOf(cursor.getString(1), cursor.getInt(0))
                )
            }
        }
    }

    private fun checkProjectsFullName(database: SupportSQLiteDatabase) {
        val sql = """WITH RECURSIVE
project_tree(Id, Name, FullName_calculated, FullName, Level) AS (
SELECT Project.ProjectID, Project.Name, Project.Name, Project.Name, 0 from Project WHERE ParentProjectProjectID is null
    UNION ALL
    SELECT Project.ProjectID, Project.Name, project_tree.FullName_calculated || ":" || Project.Name, Project.FullName, project_tree.level+1
      FROM Project JOIN project_tree ON Project.ParentProjectProjectID=project_tree.id WHERE LEVEL<99
)
select Id, FullName_calculated from project_tree where FullName_calculated!=FullName"""
        database.query(sql).use { cursor ->
            while (cursor.moveToNext()) {
                database.execSQL(
                    "UPDATE Project SET FullName=? WHERE ProjectID=?",
                    arrayOf(cursor.getString(1), cursor.getInt(0))
                )
            }
        }
    }

    private fun checkAccount(database: MoneyWalletDatabase): Int {
        var errorCount = 0
        val db = database.openHelper.readableDatabase
        db.query(
            "SELECT a.AccountID id, a.Name name FROM `Account` a " +
                    "LEFT JOIN Currency c ON c.CurrencyID=a.CurrencyCurrencyID " +
                    "WHERE c.CurrencyID IS NULL"
        ).use { cursor ->
            val idColumn = cursor.getColumnIndex("id")
            val nameColumn = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                notifyWrongAccountWithoutCurrency(
                    cursor.getUUID(idColumn) ?: emptyGuid(),
                    cursor.getString(nameColumn)
                )
                ++errorCount
            }
        }
        return errorCount
    }

    private fun checkSplitsSum(database: SupportSQLiteDatabase): Int {
        var errorCount = 0
        val notificationManager = NotificationManagerCompat.from(applicationContext)
        database.query("SELECT (SELECT total(Amount) FROM Split WHERE Split.ParentTransactionTransactionID=`Transaction`.TransactionID) as SplitSum, `Transaction`.TransactionID, `Transaction`.Amount FROM `Transaction` WHERE SplitSum != 0 AND abs(SplitSum - `Transaction`.Amount) > 1e-6")
            .use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getUUID(1)!!
                    val activityIntent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("mwapp://${TransactionEditScreen.EditorScreen.edit(id)}")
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
                                            cursor.getDouble(0),
                                            cursor.getDouble(2)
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

    private fun checkTransfers(database: MoneyWalletDatabase): Int {
        var errorCount = 0
        val db = database.openHelper.readableDatabase
        db.query(
            "SELECT t.TransactionID tid, t.OtherTransactionTransactionID otid FROM `Transaction` t " +
                    "LEFT JOIN `Transaction` ot ON ot.TransactionID=t.OtherTransactionTransactionID " +
                    "WHERE t.OtherTransactionTransactionID IS NOT NULL AND ot.TransactionID IS NULL"
        ).use { cursor ->
            val idColumn: Int
            if (cursor.moveToNext()) {
                idColumn = cursor.getColumnIndex("tid")
                do {
                    database.transactionDao[cursor.getUUID(idColumn)!!]?.let { transaction ->
                        notifyWrongTransfer(
                            transaction,
                            database.currencyDao.getForAccount(transaction.accountId)
                                ?: Currency.UNKNOWN
                        )
                    }
                    ++errorCount
                } while (cursor.moveToNext())
            }
        }
        return errorCount
    }

    private suspend fun checkTransactionAccount(database: MoneyWalletDatabase): Int {
        var errorCount = 0
        val db = database.openHelper.readableDatabase
        val mainCurrency = database.currencyDao.mainCurrency().first()
        db.query(
            "SELECT a.AccountID aid, t.TransactionID tid FROM `Transaction` t " +
                    "LEFT JOIN Account a ON a.AccountID=t.AccountAccountID " +
                    "WHERE aid IS NULL"
        ).use { cursor ->
            val idColumn: Int
            if (cursor.moveToNext()) {
                idColumn = cursor.getColumnIndex("tid")
                do {
                    database.transactionDao[cursor.getUUID(idColumn)!!]?.let { transaction ->
                        notifyWrongTransactionAccount(transaction, mainCurrency.digits)
                    }
                    ++errorCount
                } while (cursor.moveToNext())
            }
        }
        return errorCount
    }

    private suspend fun checkScheduledTransactionAccount(database: MoneyWalletDatabase): Int {
        var errorCount = 0
        val db = database.openHelper.readableDatabase
        val mainCurrency = database.currencyDao.mainCurrency().first()
        db.query(
            "SELECT a.AccountID aid, t.ScheduleID tid FROM `ScheduledTransaction` t " +
                    "LEFT JOIN Account a ON a.AccountID=t.AccountAccountID " +
                    "WHERE aid IS NULL"
        ).use { cursor ->
            val idColumn: Int
            if (cursor.moveToNext()) {
                idColumn = cursor.getColumnIndex("tid")
                do {
                    database.scheduledTransactionDao[cursor.getUUID(idColumn)!!]?.let { transaction ->
                        notifyWrongScheduledTransactionAccount(transaction, mainCurrency.digits)
                    }
                    ++errorCount
                } while (cursor.moveToNext())
            }
        }
        return errorCount
    }

    private fun checkIdUpperCase(database: SupportSQLiteDatabase) {
        val tablesNames =
            database.query("SELECT tbl_name FROM sqlite_master WHERE sql IS NOT NULL AND type='table'")
                .use { cursor ->
                    val list = ArrayList<String>()
                    while (cursor.moveToNext())
                        list.add(cursor.getString(0))
                    return@use list
                }
        tablesNames
            .forEach { tableName ->
                database.query("pragma table_info(`${tableName}`)").use { cursor ->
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
                            database.query("SELECT COUNT(*) FROM `${tableName}` WHERE UPPER($columnName) != $columnName")
                                .use { it.moveToNext() && it.getInt(0) > 0 }
                        if (hasLowerIds)
                            database.execSQL("UPDATE `${tableName}` SET $columnName=UPPER($columnName) WHERE UPPER($columnName) != $columnName")
                    }
                }
            }
    }

    private fun checkEmptyCurrencyRateDate(database: SupportSQLiteDatabase) {
        val values = ArrayList<Pair<Uuid, Uuid>>()
        database.query("SELECT RateID, ParentCurrencyCurrencyID FROM CurrencyRate WHERE Date='0001-01-01 00:00:00'")
            .use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getUUID(0) ?: continue
                    val cid = cursor.getUUID(1) ?: continue
                    values.add(Pair(id, cid))
                }
            }
        values.forEach {
            // Getting latest currency rate
            var cal = currentLocalDateTime().apply {
                date.minus(1, DateTimeUnit.DAY).atTime(time)
            }
            database.query(
                "SELECT Date FROM CurrencyRate WHERE ParentCurrencyCurrencyID=? AND Date!='0001-01-01 00:00:00' ORDER BY Date DESC LIMIT 1",
                arrayOf(it.second.asString())
            ).use { cursor ->
                if (cursor.moveToNext()) {
                    cal = DateTypeConverter.toDate(cursor.getString(0))
                }
            }
            // add second
            cal =
                cal.date.atTime(LocalTime.fromMillisecondOfDay(cal.time.toMillisecondOfDay() + 1000))
            database.execSQL(
                "UPDATE CurrencyRate SET Date=? WHERE RateID=?",
                arrayOf(DateTypeConverter.toString(cal), it.first.asString())
            )
        }
    }

    /**
     * Main currency must have only rate with value "1.0"
     * Main currency must have only one value with "1.0"
     */
    private suspend fun checkMainCurrencyRate(database: SupportSQLiteDatabase) {
        val currencyId = database.query("SELECT CurrencyID FROM Currency WHERE IsMain=1")
            .use { cursor ->
                if (cursor.moveToNext())
                    cursor.getString(0)
                else
                    ""
            }
        if (!currencyId.isNullOrBlank()) {
            val wrongRates = mutableListOf<String>()
            val mainCurrencyRates = mutableListOf<String>()
            database.query(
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
                dashboardStorage.reset()
                WidgetHelper.updateAllWidgets(applicationContext)
            }
        }
    }


    /**
     * Transaction locations might get duplicates
     */
    private fun checkTransactionLocationDuplications(database: SupportSQLiteDatabase): Int {
        val idsToRemove = mutableListOf<String>()
        database.query(
            "SELECT MAX(TransactionLocationID) FROM TransactionLocation GROUP BY ParentTransactionTransactionID HAVING COUNT(*)>1"
        )
            .use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getString(0) ?: continue
                    idsToRemove.add(id)
                }
            }
        if (idsToRemove.isNotEmpty()) {
            val list = idsToRemove.joinToString(", ") { "'$it'" }
            database.execSQL("DELETE FROM TransactionLocation WHERE TransactionLocationID IN ($list)")
            notifyTransactionLocations(idsToRemove.size)
        }
        return idsToRemove.size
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
            Uri.parse("mwapp://${TransactionEditScreen.EditorScreen.edit(transaction.id)}")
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
            Uri.parse("mwapp://${TransactionEditScreen.EditorScreen.edit(transaction.id)}")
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
            Uri.parse("mwapp://${TransactionEditScreen.EditorScreen.editSchedule(transaction.id)}")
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

    private fun checkBudgetCategoriesDuplicates(database: SupportSQLiteDatabase) {
        database.query("SELECT min(BudgetCategoryID) as ID, CategoryCategoryID, ParentBudgetBudgetID, COUNT(*) as cnt FROM BudgetCategory GROUP BY ParentBudgetBudgetID, CategoryCategoryID HAVING cnt > 1")
            .use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getUUID(cursor.getColumnIndex("ID"))!!
                    val categoryId =
                        cursor.getUUID(cursor.getColumnIndex("CategoryCategoryID"))!!
                    val budgetId =
                        cursor.getUUID(cursor.getColumnIndex("ParentBudgetBudgetID"))!!
                    database.execSQL(
                        "DELETE FROM BudgetCategory WHERE BudgetCategoryID<>? AND CategoryCategoryID=? AND ParentBudgetBudgetID=?",
                        arrayOf<Any>(
                            id.asString(),
                            categoryId.asString(),
                            budgetId.asString()
                        )
                    )
                }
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
