package ru.alexeystarchikov.moneywallet.services

import androidx.room3.RoomRawQuery
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.format.char
import kotlinx.datetime.minus
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.notifications_database_check_account_message
import moneywallet.composeapp.generated.resources.notifications_database_check_account_message_details
import moneywallet.composeapp.generated.resources.notifications_database_check_account_title
import moneywallet.composeapp.generated.resources.notifications_database_check_channel_name
import moneywallet.composeapp.generated.resources.notifications_database_check_no_error
import moneywallet.composeapp.generated.resources.notifications_database_check_scheduled_transaction_account_message
import moneywallet.composeapp.generated.resources.notifications_database_check_scheduled_transaction_account_message_details
import moneywallet.composeapp.generated.resources.notifications_database_check_scheduled_transaction_account_title
import moneywallet.composeapp.generated.resources.notifications_database_check_splits_message
import moneywallet.composeapp.generated.resources.notifications_database_check_splits_message_details
import moneywallet.composeapp.generated.resources.notifications_database_check_splits_title
import moneywallet.composeapp.generated.resources.notifications_database_check_transaction_account_message
import moneywallet.composeapp.generated.resources.notifications_database_check_transaction_account_message_details
import moneywallet.composeapp.generated.resources.notifications_database_check_transaction_account_title
import moneywallet.composeapp.generated.resources.notifications_database_check_transaction_location_duplication_message
import moneywallet.composeapp.generated.resources.notifications_database_check_transaction_location_duplication_title
import moneywallet.composeapp.generated.resources.notifications_database_check_transfer_message
import moneywallet.composeapp.generated.resources.notifications_database_check_transfer_message_details
import moneywallet.composeapp.generated.resources.notifications_database_check_transfer_title
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.integrityCheck
import ru.alexeystarchikov.moneywallet.dao.quickCheck
import ru.alexeystarchikov.moneywallet.dao.reindex
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.DatabaseMaintenanceNotifier
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.roundBy
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes

class DatabaseMaintenanceProcessor(
    private val database: IMoneyWalletDatabase,
    private val dashboardStorage: DashboardTotalsStorage,
    private val widgetHelper: WidgetHelper,
    private val notifier: DatabaseMaintenanceNotifier,
    private val platform: Platform,
    private val transactionPreferences: TransactionPreferenceAccessor,
    private val crashLogger: CrashLogger
) {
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

    suspend fun process(shouldShowSuccess: Boolean) {
        notifier.init()
        var hasError = false
        val integrityCheckError = integrityCheck { }
        if (integrityCheckError.isNotBlank()) {
            hasError = true
        }

        hasError = !databaseCheck {} || hasError

        if (!hasError && shouldShowSuccess) {
            notifySuccess()
        }
    }

    suspend fun integrityCheck(log: suspend (String) -> Unit): String {
        notifier.init()
        var checkResult = database.serviceDao.integrityCheck()
        if (checkResult.lowercase() != "ok") {
            log(checkResult)
        }
        if (checkResult.lowercase().contains("wrong # of entries in index")) {
            notifier.notify(
                getString(Res.string.notifications_database_check_channel_name),
                getString(Res.string.notifications_database_check_no_error)
            )
            database.serviceDao.reindex()
            checkResult = database.serviceDao.integrityCheck()
        }

        if (checkResult.lowercase() == "ok")
            return ""

        if (checkResult.isBlank()) {
            checkResult = database.serviceDao.quickCheck()
            if (checkResult.isBlank() || checkResult.lowercase() == "ok")
                return ""
        }
        return checkResult
    }

    suspend fun databaseCheck(onError: suspend (Throwable) -> Unit): Boolean {
        var hasError = false
        database.runInTransaction {
            try {
                checkCategoriesFullName()
                checkProjectsFullName()
                checkReceiversFullName()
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
                    crashLogger.logError(e, "DatabaseMaintenanceProcessor")
                hasError = true
                onError(e)
            }
        }
        return !hasError
    }

    suspend fun notifySuccess() {
        notifier.notify(
            getString(Res.string.notifications_database_check_channel_name),
            getString(Res.string.notifications_database_check_no_error)
        )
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
        val categoriesToUpdate = database.categoryDao.query(RoomRawQuery(sql))
        for (item in categoriesToUpdate) {
            val category = database.categoryDao.getFlow(item.id).first()!!
            category.fullName = item.fullName
            database.categoryDao.update(category)
        }
    }

    private suspend fun checkProjectsFullName() {
        database.projectDao.getProjectsWithIncorrectFullName().forEach { item ->
            val project = database.projectDao.get(item.id)!!
            project.fullName = item.fullName
            database.projectDao.update(project)
        }
    }

    private suspend fun checkReceiversFullName() =
        database.receiverDao.getReceiversWithIncorrectFullName().forEach { database.receiverDao.update(it) }

    private suspend fun checkAccount(): Int {
        var errorCount = 0
        database.accountDao.query(
            RoomRawQuery(
                "SELECT a.AccountID AS AccountID, a.Name AS Name FROM `Account` a " +
                        "LEFT JOIN Currency c ON c.CurrencyID=a.CurrencyCurrencyID " +
                        "WHERE c.CurrencyID IS NULL"
            )
        ).forEach { item ->
            notifier.notifyBigText(
                "mwapp://account-details/${item.id.asString()}",
                getString(Res.string.notifications_database_check_account_title),
                getString(Res.string.notifications_database_check_account_message),
                getString(
                    Res.string.notifications_database_check_account_message_details,
                    item.name
                )
            )
            ++errorCount
        }
        return errorCount
    }

    private suspend fun checkSplitsSum(): Int {
        var errorCount = 0
        database.serviceDao.querySplitSumData().forEach { item ->
            notifier.notifyBigText(
                TransactionEditRoutes.Editor.editDeepLink(item.transactionId),
                getString(Res.string.notifications_database_check_splits_title),
                getString(Res.string.notifications_database_check_splits_message),
                getString(
                    Res.string.notifications_database_check_splits_message_details,
                    platform.formatNumber(item.splitSum, 2),
                    platform.formatNumber(item.transactionAmount)
                )
            )
            ++errorCount
        }
        return errorCount
    }

    private suspend fun checkTransfers(): Int {
        var errorCount = 0
        val preserveDecimals = transactionPreferences.preserveDecimalsFlow.first()
        database.transactionDao.getTransactions(
            RoomRawQuery(
                "SELECT t.* FROM `Transaction` t " +
                        "LEFT JOIN `Transaction` ot ON ot.TransactionID=t.OtherTransactionTransactionID " +
                        "WHERE t.OtherTransactionTransactionID IS NOT NULL AND ot.TransactionID IS NULL"
            )
        ).forEach { item ->
            val currency =
                database.currencyDao.getForAccount(item.accountId) ?: Currency.UNKNOWN
            notifier.notifyBigText(
                TransactionEditRoutes.Editor.editDeepLink(item.id),
                getString(Res.string.notifications_database_check_transfer_title),
                getString(Res.string.notifications_database_check_transfer_message),
                getString(
                    Res.string.notifications_database_check_transfer_message_details,
                    LocalDate.Format {
                        day()
                        char('.')
                        monthNumber()
                        char('.')
                        year()
                    }.format(item.date.date),
                    item.amount.formatWith(platform, currency, preserveDecimals)
                )
            )
            ++errorCount
        }
        return errorCount
    }

    private suspend fun checkTransactionAccount(): Int {
        var errorCount = 0
        val mainCurrency = database.currencyDao.mainCurrency().first()
        database.transactionDao.getTransactions(
            RoomRawQuery(
                "SELECT t.* FROM `Transaction` t " +
                        "LEFT JOIN Account a ON a.AccountID=t.AccountAccountID " +
                        "WHERE a.AccountID IS NULL"
            )
        ).forEach { item ->
            notifier.notifyBigText(
                TransactionEditRoutes.Editor.editDeepLink(item.id),
                getString(Res.string.notifications_database_check_transaction_account_title),
                getString(Res.string.notifications_database_check_transaction_account_message),
                getString(
                    Res.string.notifications_database_check_transaction_account_message_details,
                    localDateFormat.format(item.date),
                    platform.formatNumber(
                        item.amount.roundBy(mainCurrency.digits).toDouble()
                    )
                )
            )
            ++errorCount
        }
        return errorCount
    }

    private suspend fun checkScheduledTransactionAccount(): Int {
        var errorCount = 0
        val mainCurrency = database.currencyDao.mainCurrency().first()
        database.scheduledTransactionDao.getSchedulesWithoutAccount().forEach { item ->
            notifier.notifyBigText(
                "${TransactionEditRoutes.Editor.editDeepLink(item.id)}&schedule=true",
                getString(Res.string.notifications_database_check_scheduled_transaction_account_title),
                getString(Res.string.notifications_database_check_scheduled_transaction_account_message),
                getString(
                    Res.string.notifications_database_check_scheduled_transaction_account_message_details,
                    localDateFormat.format(item.nextPayDate),
                    platform.formatNumber(
                        item.amount.roundBy(mainCurrency.digits).toDouble()
                    )
                )
            )
            ++errorCount
        }
        return errorCount
    }

    private suspend fun checkIdUpperCase() {
        val tables = database.serviceDao.getTables()
        tables.forEach { table ->
            database.serviceDao.getColumns(table.name)
                .firstOrNull { it.type == "TEXT" && it.isPK }?.let { pk ->
                    val hasLowerIds = database.serviceDao.exec(
                        RoomRawQuery("SELECT COUNT(*) FROM `${table.name}` WHERE UPPER(${pk.name}) != ${pk.name}")
                    ) > 0
                    if (hasLowerIds)
                        database.serviceDao.exec(
                            RoomRawQuery(
                                "UPDATE `${table.name}` SET ${pk.name}=UPPER(${pk.name}) WHERE UPPER(${pk.name}) != ${pk.name}"
                            )
                        )
                }
        }
    }

    private suspend fun checkEmptyCurrencyRateDate() {
        database.serviceDao.getRatesWithEmptyDates().forEach {
            // Getting latest currency rate
            var cal = currentLocalDateTime().apply {
                date.minus(1, DateTimeUnit.DAY).atTime(time)
            }
            database.serviceDao.getRateWithLatestDate(it.id).firstOrNull()?.let { r ->
                if (r.date != null)
                    cal = r.date!!
            }
            // add one second
            cal =
                cal.date.atTime(LocalTime.fromMillisecondOfDay(cal.time.toMillisecondOfDay() + 1000))
            it.date = cal
            database.currencyRateDao.update(it)
        }
    }

    /**
     * Main currency must have only rate with value "1.0"
     * Main currency must have only one value with "1.0"
     */
    private suspend fun checkMainCurrencyRate() {
        val mainCurrency = database.currencyDao.main()
        if (mainCurrency != null) {
            val wrongRates = mutableListOf<CurrencyRate>()
            val mainCurrencyRates = mutableListOf<CurrencyRate>()
            database.currencyRateDao.rates(mainCurrency.id)
                .forEach { currencyRate ->
                    if ((currencyRate.rate!! - 1) > 1e-6)
                        wrongRates.add(currencyRate)
                    else
                        mainCurrencyRates.add(currencyRate)
                }
            val ratesToRemove = mainCurrencyRates.drop(1).union(wrongRates)
            ratesToRemove.forEach {
                database.currencyRateDao.remove(it)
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
        database.serviceDao.getTransactionLocationDuplicates().forEach {
            database.serviceDao.deleteTransactionLocation(it)
            ++removed
        }
        if (removed > 0) {
            notifier.notify(
                getString(Res.string.notifications_database_check_transaction_location_duplication_title),
                getString(
                    Res.string.notifications_database_check_transaction_location_duplication_message,
                    removed
                )
            )
        }
        return removed
    }

    private suspend fun checkBudgetCategoriesDuplicates() {
        database.serviceDao.getBudgetCategoryDuplicates().forEach { item ->
            database.serviceDao.deleteBudgetCategory(
                item.id,
                item.categoryId,
                item.budgetId
            )
        }
    }
}
