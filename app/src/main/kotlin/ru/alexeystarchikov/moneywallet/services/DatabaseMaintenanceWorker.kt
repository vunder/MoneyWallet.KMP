package ru.alexeystarchikov.moneywallet.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.datastore.core.*
import androidx.datastore.preferences.*
import androidx.datastore.preferences.core.*
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase.Companion.createInstance
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import kotlin.random.Random

class DatabaseMaintenanceWorker(context: Context, workerParams: WorkerParameters) : CoroutineWorker(context, workerParams) {
    private val dataStore: DataStore<Preferences> by lazy {
        applicationContext.createDataStore(
                name = PREFS_NAME,
                migrations = listOf(SharedPreferencesMigration(applicationContext, PREFS_NAME))
        )
    }
    private val notificationId = Random.nextInt()

    override suspend fun doWork(): Result {
        notifyStatus(true)
        //Creating notification
        createNotificationChannel()
        val database = createInstance(applicationContext)
        val helper = database.openHelper.writableDatabase
        checkCategoriesFullName(helper)
        checkProjectsFullName(helper)
        var hasError = checkSplitsSum(helper) > 0
        hasError = checkTransfers(database) > 0 || hasError
        hasError = checkTransactionAccount(database) > 0 || hasError
        checkBudgetCategoriesDuplicates(helper)
        helper.execSQL("VACUUM;")
        database.close()
        notifyStatus(false)
        if (!hasError && inputData.getBoolean(IS_MANUAL_LAUNCH, false)) {
            notifySuccessCheck()
        }
        return Result.success(resultData)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = getString(R.string.notifications_database_check_channel_name)
            val descriptionText = getString(R.string.notifications_database_check_channel_description)
            val importance = NotificationManager.IMPORTANCE_HIGH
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

    private fun checkCategoriesFullName(database: SupportSQLiteDatabase) {
        val sql = """WITH RECURSIVE
category_tree(Id, Name, FullName_calculated, FullName, Level) AS (
SELECT Category.CategoryID, Category.Name, Category.Name, Category.Name, 0 from Category WHERE ParentCategoryCategoryID is null
    UNION ALL
    SELECT Category.CategoryID, Category.Name, category_tree.FullName_calculated || ":" || Category.Name, Category.FullName, category_tree.level+1
      FROM Category JOIN category_tree ON Category.ParentCategoryCategoryID=category_tree.id WHERE LEVEL<99
)
select Id, FullName_calculated from category_tree where FullName_calculated!=FullName"""
        val cursor = database.query(sql)
        while (cursor.moveToNext()) {
            database.execSQL("UPDATE Category SET FullName=? WHERE ProjectID=?", arrayOf(cursor.getString(1), cursor.getInt(0)))
        }
        cursor.close()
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
        val cursor = database.query(sql)
        while (cursor.moveToNext()) {
            database.execSQL("UPDATE Project SET FullName=? WHERE ProjectID=?", arrayOf(cursor.getString(1), cursor.getInt(0)))
        }
        cursor.close()
    }

    private fun checkSplitsSum(database: SupportSQLiteDatabase): Int {
        var errorCount = 0
        val notificationManager = NotificationManagerCompat.from(applicationContext)
        val cursor = database.query("SELECT (SELECT total(Amount) FROM Split WHERE Split.ParentTransactionTransactionID=`Transaction`.TransactionID) as SplitSum, * FROM `Transaction` WHERE SplitSum != 0 AND abs(SplitSum - `Transaction`.Amount) > 1e-6")
        while (cursor.moveToNext()) {
            val id = cursor.getInt(cursor.getColumnIndex("TransactionID"))
            val activityIntent = newIntent(applicationContext, id)
            // Using different requestCode to avoid the same intent for all notifications
            // Other way - set different action for activityIntent
            // https://medium.com/@krossovochkin/android-notifications-overview-and-pitfalls-517d1118ec83
            val contentIntent = PendingIntent.getActivity(applicationContext, id, activityIntent, PendingIntent.FLAG_UPDATE_CURRENT)

            @Suppress("DEPRECATION")
            val builder = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(applicationContext, CHANNEL_ID) else Notification.Builder(applicationContext))
                    .setSmallIcon(R.drawable.ic_stat_tile)
                    .setContentTitle(getString(R.string.notifications_database_check_splits_title))
                    .setAutoCancel(true)
                    .setStyle(Notification.BigTextStyle()
                            .setSummaryText(getString(R.string.notifications_database_check_splits_message))
                            .bigText(applicationContext.getString(
                                    R.string.notifications_database_check_splits_message_details,
                                    cursor.getFloat(cursor.getColumnIndex("SplitSum")),
                                    cursor.getFloat(cursor.getColumnIndex("Amount")))
                            )
                    )
                    .setContentIntent(contentIntent)
            notificationManager.notify(id, builder.build())
            ++errorCount
        }
        return errorCount
    }

    private fun checkTransfers(database: MoneyWalletDatabase): Int {
        var errorCount = 0
        val db = database.openHelper.readableDatabase
        db.query("SELECT TransactionID, OtherTransactionTransactionID FROM `Transaction` WHERE OtherTransactionTransactionID IS NOT NULL").use { cursor ->
            val idColumn: Int
            val otherIdColumn: Int
            if (cursor.moveToNext()) {
                idColumn = cursor.getColumnIndex("TransactionID")
                otherIdColumn = cursor.getColumnIndex("OtherTransactionTransactionID")
                do {
                    val otherId = cursor.getInt(otherIdColumn)
                    if (!transactionExists(otherId, db)) {
                        database.transactionDao[cursor.getInt(idColumn)]?.let { transaction ->
                            notifyWrongTransfer(transaction, database.currencyDao.getForAccount(transaction.accountId))
                        }
                        ++errorCount
                    }
                } while (cursor.moveToNext())
            }
        }
        return errorCount
    }

    private fun checkTransactionAccount(database: MoneyWalletDatabase): Int {
        var errorCount = 0
        val db = database.openHelper.readableDatabase
        val mainCurrency = database.currencyDao.mainCurrency
        db.query("SELECT a.AccountID aid, t.TransactionID tid FROM `Transaction` t " +
                "LEFT JOIN Account a ON a.AccountID=t.AccountAccountID " +
                "WHERE aid IS NULL").use { cursor ->
            val idColumn: Int
            if (cursor.moveToNext()) {
                idColumn = cursor.getColumnIndex("tid")
                do {
                    database.transactionDao[cursor.getInt(idColumn)]?.let { transaction ->
                        notifyWrongTransactionAccount(transaction, mainCurrency?.digits ?: 2)
                    }
                    ++errorCount
                } while (cursor.moveToNext())
            }
        }
        return errorCount
    }

    private fun transactionExists(id: Int, database: SupportSQLiteDatabase): Boolean {
        database.query("SELECT TransactionID FROM `Transaction` WHERE TransactionID=?", arrayOf<Any>(id)).use { cursor -> return cursor.moveToNext() }
    }

    private fun notifyWrongTransfer(transaction: Transaction, currency: Currency) {
        val activityIntent = newIntent(applicationContext, transaction.id)
        // Using different requestCode to avoid the same intent for all notifications
        // Other way - set different action for activityIntent
        // https://medium.com/@krossovochkin/android-notifications-overview-and-pitfalls-517d1118ec83
        val contentIntent = PendingIntent.getActivity(applicationContext, transaction.id, activityIntent, PendingIntent.FLAG_UPDATE_CURRENT)

        @Suppress("DEPRECATION")
        val builder = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(applicationContext, CHANNEL_ID) else Notification.Builder(applicationContext))
                .setSmallIcon(R.drawable.ic_stat_tile)
                .setContentTitle(getString(R.string.notifications_database_check_transfer_title))
                .setAutoCancel(true)
                .setStyle(Notification.BigTextStyle()
                        .setSummaryText(getString(R.string.notifications_database_check_transfer_message))
                        .bigText(applicationContext.getString(
                                R.string.notifications_database_check_transfer_message_details,
                                SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(transaction.date),
                                currency.amountToText(transaction.amount))
                        )
                )
                .setContentIntent(contentIntent)
        val notificationManager = NotificationManagerCompat.from(applicationContext)
        notificationManager.notify(transaction.id, builder.build())
    }

    private fun notifyWrongTransactionAccount(transaction: Transaction, digits: Int) {
        val activityIntent = newIntent(applicationContext, transaction.id)
        // Using different requestCode to avoid the same intent for all notifications
        // Other way - set different action for activityIntent
        // https://medium.com/@krossovochkin/android-notifications-overview-and-pitfalls-517d1118ec83
        val contentIntent = PendingIntent.getActivity(applicationContext, transaction.id, activityIntent, PendingIntent.FLAG_UPDATE_CURRENT)

        @Suppress("DEPRECATION")
        val builder = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(applicationContext, CHANNEL_ID) else Notification.Builder(applicationContext))
                .setSmallIcon(R.drawable.ic_stat_tile)
                .setContentTitle(getString(R.string.notifications_database_check_transaction_account_title))
                .setAutoCancel(true)
                .setStyle(Notification.BigTextStyle()
                        .setSummaryText(getString(R.string.notifications_database_check_transaction_account_message))
                        .bigText(applicationContext.getString(
                                R.string.notifications_database_check_transaction_account_message_details,
                                SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(transaction.date),
                                NumberFormat.getInstance().format(transaction.amount.setScale(digits, RoundingMode.HALF_EVEN).toDouble()))
                        )
                )
                .setContentIntent(contentIntent)
        val notificationManager = NotificationManagerCompat.from(applicationContext)
        notificationManager.notify(transaction.id, builder.build())
    }

    private val resultData: Data
        get() = Data.Builder()
                .putLong(LAST_EXECUTED_TIME, Calendar.getInstance(Locale.getDefault()).timeInMillis)
                .build()

    private suspend fun notifyStatus(progress: Boolean) {
        dataStore.edit {
            it[longPreferencesKey(LAST_EXECUTED_TIME)] = Calendar.getInstance(Locale.getDefault()).timeInMillis
            it[booleanPreferencesKey(IS_PROGRESS)] = progress
            it[booleanPreferencesKey(IS_SUCCESS)] = true
        }
    }

    private fun checkBudgetCategoriesDuplicates(database: SupportSQLiteDatabase) {
        database.query("SELECT min(BudgetCategoryID) as ID, CategoryCategoryID, ParentBudgetBudgetID, COUNT(*) as cnt FROM BudgetCategory GROUP BY ParentBudgetBudgetID, CategoryCategoryID HAVING cnt > 1").use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getInt(cursor.getColumnIndex("ID"))
                val categoryId = cursor.getInt(cursor.getColumnIndex("CategoryCategoryID"))
                val budgetId = cursor.getInt(cursor.getColumnIndex("ParentBudgetBudgetID"))
                database.execSQL("DELETE FROM BudgetCategory WHERE BudgetCategoryID<>? AND CategoryCategoryID=? AND ParentBudgetBudgetID=?", arrayOf<Any>(id, categoryId, budgetId))
            }
        }
    }

    private fun notifySuccessCheck() {
        @Suppress("DEPRECATION")
        val builder = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(applicationContext, CHANNEL_ID) else Notification.Builder(applicationContext))
                .setSmallIcon(R.drawable.ic_stat_tile)
                .setContentTitle(getString(R.string.notifications_database_check_channel_name))
                .setContentText(getString(R.string.notifications_database_check_no_error))
                .setAutoCancel(true)
        val notificationManager = NotificationManagerCompat.from(applicationContext)
        notificationManager.notify(notificationId, builder.build())
    }

    companion object {
        const val JOB_UNIQUE_NAME = "DatabaseMaintenance"
        val PREFS_NAME = DatabaseMaintenanceWorker::class.simpleName!!
        const val IS_MANUAL_LAUNCH = "IS_MANUAL_LAUNCH"
        private const val CHANNEL_ID = "splits_sum_check_channel"
        private const val LAST_EXECUTED_TIME = "last_executed_time"
        private const val IS_PROGRESS = "is_progress"
        private const val IS_SUCCESS = "is_success"
    }

    init {
        AppLanguageHelper.changeLanguage(context)
    }
}
