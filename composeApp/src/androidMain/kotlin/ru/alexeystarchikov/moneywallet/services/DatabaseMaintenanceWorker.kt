package ru.alexeystarchikov.moneywallet.services

import android.content.Context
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
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.format.char
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import ru.alexeystarchikov.moneywallet.BasicCoroutineWorker
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.integrityCheck
import ru.alexeystarchikov.moneywallet.dao.quickCheck
import ru.alexeystarchikov.moneywallet.dao.reindex
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.domain.DatabaseMaintenanceNotifier
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.toDouble
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.models.worklog.LaunchType
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.models.worklog.Worklog
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen
import java.text.NumberFormat
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import kotlin.uuid.Uuid

class DatabaseMaintenanceWorker(
    context: Context,
    workerParams: WorkerParameters,
    wdb: IWorkDatabase,
    private val moneyWalletDatabase: MoneyWalletDatabase,
    private val dashboardStorage: DashboardTotalsStorage,
    private val widgetHelper: WidgetHelper,
    private val notifier: DatabaseMaintenanceNotifier
) : BasicCoroutineWorker(context, workerParams, wdb) {
    private val localDateFormat = LocalDateTime.Format {
        year()
        char('-')
        monthNumber()
        char('-')
        day()
        char(' ')
        hour()
        char(':')
        minute()
        char(':')
        second()
    }

    override fun getLaunchType(): LaunchType {
        return if (inputData.getBoolean(
                IS_MANUAL_LAUNCH,
                false
            )
        ) LaunchType.Manual else LaunchType.Periodical
    }

    override suspend fun processWork(wdb: IWorkDatabase, work: Work): Result {
        //Creating notification
        notifier.init()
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
                notifier.notify(
                    getString(R.string.notifications_database_check_channel_name),
                    getString(R.string.notifications_database_check_no_error)
                )
        }
        return Result.success(resultData)
    }

    private suspend fun integrityCheck(wdb: IWorkDatabase, work: Work) {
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
            notifier.notify(
                getString(R.string.notifications_database_check_channel_name),
                getString(R.string.notifications_database_check_no_error)
            )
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
SELECT Category.CategoryID, Category.Name, Category.Name, Category.Name, 0 FROM Category WHERE ParentCategoryCategoryID IS NULL AND Category.CategoryID IS NOT NULL
    UNION ALL
    SELECT Category.CategoryID, Category.Name, category_tree.FullName_calculated || ":" || Category.Name, Category.FullName, category_tree.level+1
      FROM Category JOIN category_tree ON Category.ParentCategoryCategoryID=category_tree.id WHERE Category.CategoryID IS NOT NULL AND LEVEL<99
)
SELECT Id AS CategoryID, FullName_calculated AS FullName, '' AS Name, 0 AS IsIncome, NULL as Description, NULL AS ParentCategoryCategoryID FROM category_tree WHERE category_tree.FullName_calculated!=category_tree.FullName"""
        val categoriesToUpdate = moneyWalletDatabase.categoryDao.query(RoomRawQuery(sql))
        for (item in categoriesToUpdate) {
            val category = moneyWalletDatabase.categoryDao.getFlow(item.id).first()!!
            category.fullName = item.fullName
            moneyWalletDatabase.categoryDao.update(category)
        }
    }

    private suspend fun checkProjectsFullName() {
        moneyWalletDatabase.projectDao.getProjectsWithIncorrectFullName().forEach { item ->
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
            notifier.notifyBigText(
                "mwapp://account-details/${item.id.asString()}",
                getString(R.string.notifications_database_check_account_title),
                getString(R.string.notifications_database_check_account_message),
                getString(
                    R.string.notifications_database_check_account_message_details,
                    item.name
                )
            )
            ++errorCount
        }
        return errorCount
    }

    private suspend fun checkSplitsSum(): Int {
        var errorCount = 0
        moneyWalletDatabase.serviceDao.querySplitSumData().forEach { item ->
            notifier.notifyBigText(
                "mwapp://${TransactionEditScreen.EditorScreen.edit(item.transactionId)}",
                getString(R.string.notifications_database_check_splits_title),
                getString(R.string.notifications_database_check_splits_message),
                getString(
                    R.string.notifications_database_check_splits_message_details,
                    item.splitSum,
                    item.transactionAmount
                )
            )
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
            val currency =
                moneyWalletDatabase.currencyDao.getForAccount(item.accountId) ?: Currency.UNKNOWN
            notifier.notifyBigText(
                "mwapp://${TransactionEditScreen.EditorScreen.edit(item.id)}",
                getString(R.string.notifications_database_check_transfer_title),
                getString(R.string.notifications_database_check_transfer_message),
                applicationContext.getString(
                    R.string.notifications_database_check_transfer_message_details,
                    LocalDate.Format {
                        day()
                        char('.')
                        monthNumber()
                        char('.')
                        year()
                    }.format(item.date.date),
                    currency.amountToText(item.amount)
                )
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
            notifier.notifyBigText(
                "mwapp://${TransactionEditScreen.EditorScreen.edit(item.id)}",
                getString(R.string.notifications_database_check_transaction_account_title),
                getString(R.string.notifications_database_check_transaction_account_message),
                applicationContext.getString(
                    R.string.notifications_database_check_transaction_account_message_details,
                    localDateFormat.format(item.date),
                    NumberFormat.getInstance().format(
                        item.amount.scale(mainCurrency.digits.toLong()).toDouble()
                    )
                )
            )
            ++errorCount
        }
        return errorCount
    }

    private suspend fun checkScheduledTransactionAccount(): Int {
        var errorCount = 0
        val mainCurrency = moneyWalletDatabase.currencyDao.mainCurrency().first()
        moneyWalletDatabase.scheduledTransactionDao.getSchedulesWithoutAccount().forEach { item ->
            notifier.notifyBigText(
                "mwapp://${TransactionEditScreen.EditorScreen.editSchedule(item.id)}",
                getString(R.string.notifications_database_check_scheduled_transaction_account_title),
                getString(R.string.notifications_database_check_scheduled_transaction_account_message),
                getString(
                    R.string.notifications_database_check_scheduled_transaction_account_message_details,
                    localDateFormat.format(item.nextPayDate),
                    NumberFormat.getInstance().format(
                        item.amount.scale(mainCurrency.digits.toLong()).toDouble()
                    )
                )
            )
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
        if (removed > 0) {
            notifier.notify(
                getString(R.string.notifications_database_check_transaction_location_duplication_title),
                getString(
                    R.string.notifications_database_check_transaction_location_duplication_message,
                    removed
                )
            )
        }
        return removed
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

    companion object {
        private const val JOB_UNIQUE_NAME = "DatabaseMaintenance"
        private const val IS_MANUAL_LAUNCH = "IS_MANUAL_LAUNCH"
        private const val SUPPRESS_SUCCESS_NOTIFICATION = "SUPPRESS_SUCCESS_NOTIFICATION"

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
            } catch (_: ExecutionException) {
                policy = ExistingPeriodicWorkPolicy.UPDATE
            } catch (_: InterruptedException) {
                policy = ExistingPeriodicWorkPolicy.UPDATE
            }
            val now = currentLocalDateTime()
            var calendar = currentLocalDateTime().date.atTime(12, 0)
            if (now > calendar)
                calendar = calendar.date.plus(1, DateTimeUnit.DAY).atTime(12, 0)
            val scheduleRequest =
                PeriodicWorkRequest.Builder(
                    DatabaseMaintenanceWorker::class.java,
                    2,
                    TimeUnit.DAYS
                )
                    .setInitialDelay(
                        calendar.toInstant(TimeZone.currentSystemDefault())
                            .toEpochMilliseconds() - now.toInstant(TimeZone.currentSystemDefault())
                            .toEpochMilliseconds(),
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
