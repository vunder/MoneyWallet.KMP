package ru.alexeystarchikov.moneywallet.services

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.DashboardHelper
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationModel
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
class TransactionsWatcherService(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: ApplicationPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage
) {
    private val _job = Job()
    private var _eventsReceiver = EventsReceiver()
    private var _yearMonth = 0

    fun destroy() {
        _job.cancel()
        _eventsReceiver.unsubscribe()
    }

    private suspend fun onTransactionNotification(pair: TransactionNotificationPair) {
        try {
            if (pair.first != null) {
                processTransactionForReview(pair.first, true)
                processTransactionForBudgets(pair.first, true)
            }
            if (pair.second != null) {
                processTransactionForReview(pair.second, false)
                processTransactionForBudgets(pair.second, false)
            }
        } catch (ex: Throwable) {
            CrashesHelper.logError(
                ex,
                "onTransactionNotification",
                mutableMapOf("pair" to Json.encodeToString(pair))
            )
        }
    }

    private suspend fun processTransactionForReview(
        transactionNotification: TransactionNotification,
        negative: Boolean
    ) {
        doProcessTransactionForReview(
            transactionNotification.Transaction,
            transactionNotification.OtherTransaction != null,
            negative
        )
        if (transactionNotification.OtherTransaction != null) {
            doProcessTransactionForReview(
                transactionNotification.OtherTransaction,
                true,
                negative
            )
        }
    }

    private suspend fun doProcessTransactionForReview(
        transaction: TransactionNotificationModel?,
        isTransfer: Boolean,
        negative: Boolean
    ) {
        if (transaction?.Amount == null
            || transaction.Account == null
            || transaction.Amount!!.compareTo(BigDecimal.ZERO) == 0
            || !database.accountDao.isConsidered(transaction.Account!!.id)
        ) {
            return
        }
        var amount = transaction.Amount ?: BigDecimal.ZERO
        val currency =
            database.currencyDao.getForAccount(transaction.Account!!.id) ?: Currency.UNKNOWN
        if (!currency.isMain) {
            val cursor = database.query(
                SQLQueryHelper.getCurrencyRateStatementForCurrency("?", "?"),
                arrayOf(DateTypeConverter.toString(transaction.Date), currency.id.asString())
            )
            if (cursor.moveToNext()) {
                val rate = cursor.getDouble(0)
                if (rate != 0.0) {
                    amount = amount!!.multiply(BigDecimal.valueOf(rate))
                }
            }
            cursor.close()
        }
        dashboardStorage.updateIfNeeded { accessor ->
            val positiveAmount = amount!! > BigDecimal.ZERO
            val reviewHelper = DashboardHelper(_yearMonth)
            if (!isTransfer) {
                //Day
                if (transaction.Date!! > reviewHelper.dayStart!!
                    && transaction.Date!! < reviewHelper.dayEnd!!
                ) {
                    if (positiveAmount) {
                        accessor.updateDailyIncome {
                            if (negative) it.subtract(amount) else it.add(amount)
                        }
                    } else {
                        accessor.updateDailyExpense {
                            if (negative) it.subtract(amount) else it.add(amount)
                        }
                    }
                }
                //Week
                if (transaction.Date!! > reviewHelper.weekStart!!
                    && transaction.Date!! < reviewHelper.weekEnd!!
                ) {
                    if (positiveAmount) {
                        accessor.updateWeeklyIncome {
                            if (negative) it.subtract(amount) else it.add(amount)
                        }
                    } else {
                        accessor.updateWeeklyExpense {
                            if (negative) it.subtract(amount) else it.add(amount)
                        }
                    }
                }
                //Month
                if (transaction.Date!! > reviewHelper.monthStart!!
                    && transaction.Date!! < reviewHelper.monthEnd!!
                ) {
                    if (positiveAmount) {
                        accessor.updateMonthlyIncome {
                            if (negative) it.subtract(amount) else it.add(amount)
                        }
                    } else {
                        accessor.updateMonthlyExpense {
                            if (negative) it.subtract(amount) else it.add(amount)
                        }
                    }
                }
                //Year
                if (transaction.Date!! > reviewHelper.yearStart!!
                    && transaction.Date!! < reviewHelper.yearEnd!!
                ) {
                    if (positiveAmount) {
                        accessor.updateYearlyIncome {
                            if (negative) it.subtract(amount) else it.add(amount)
                        }
                    } else {
                        accessor.updateYearlyExpense {
                            if (negative) it.subtract(amount) else it.add(amount)
                        }
                    }
                }
            }
            //Total balance
            accessor.updateTotal {
                if (negative) it.subtract(amount) else it.add(amount)
            }
        }
    }

    private fun processTransactionForBudgets(
        notification: TransactionNotification,
        negative: Boolean
    ) {
        if (notification.Transaction?.Amount == null
            || notification.Transaction!!.Amount!!.compareTo(BigDecimal.ZERO) == 0
            || notification.Transaction?.Account == null
            || !notification.Transaction!!.Account!!.isConsiderBalance
        ) {
            return
        }
        val budgets = database.budgetDao.all
        for (budget in budgets) {
            val budgetTypeHelper = BudgetTypeHelper(budget.type, budget.startDate, budget.endDate)
            if (notification.Transaction!!.Date!! >= budgetTypeHelper.dateStart &&
                notification.Transaction!!.Date!! < budgetTypeHelper.dateEnd
            ) {
                val categories = database.budgetDao.getCategories(budget.id)
                val accounts = database.budgetDao.getAccounts(budget.id)
                val projects: MutableList<Project?> =
                    database.budgetDao.getProjects(budget.id).toMutableList()
                if (database.budgetDao.hasNullProject(budget.id) && !projects.contains(null)) {
                    projects.add(null)
                }
                val receivers: MutableList<Receiver?> =
                    database.budgetDao.getReceivers(budget.id).toMutableList()
                if (database.budgetDao.hasNullReceiver(budget.id) && !receivers.contains(null)) {
                    receivers.add(null)
                }
                val tags = database.budgetDao.getTags(budget.id)
                doProcessTransactionForBudgets(
                    budget, notification.Transaction, categories, accounts,
                    projects, receivers, tags, negative
                )
                if (notification.OtherTransaction != null) {
                    doProcessTransactionForBudgets(
                        budget, notification.OtherTransaction, categories, accounts,
                        projects, receivers, tags, negative
                    )
                }
            }
        }
    }

    private fun doProcessTransactionForBudgets(
        budget: Budget,
        transaction: TransactionNotificationModel?,
        categories: List<Category>,
        accounts: List<Account>,
        projects: List<Project?>,
        receivers: List<Receiver?>,
        tags: List<String>,
        negative: Boolean
    ) {
        val hasSplits = transaction!!.Splits != null && transaction.Splits!!.isNotEmpty()
        if (accounts.isNotEmpty() && !accounts.contains(transaction.Account)) {
            return
        }
        if ((transaction.Category == null || !categories.contains(transaction.Category!!)) && !hasSplits) {
            return
        }
        if (projects.isNotEmpty() && !projects.contains(transaction.Project) && !hasSplits) {
            return
        }
        if (receivers.isNotEmpty() && !receivers.contains(transaction.Receiver)) {
            return
        }
        if (tags.isNotEmpty()
            && transaction.Tags != null
            && tags.intersect(transaction.Tags!!.toSet()).isNotEmpty()
        ) {
            return
        }
        var balance = budget.balance
        val budgetTypeHelper = BudgetTypeHelper(budget.type, budget.startDate, budget.endDate)
        if (balance == null || budget.lastUpdate == null || budgetTypeHelper.dateStart > budget.lastUpdate!! || budgetTypeHelper.dateEnd <= budget.lastUpdate!!) {
            balance = BudgetBalanceHelper.getBudgetBalance(budget, database, currentLocalDateTime())
        }
        val currency = database.currencyDao[transaction.Account!!.currencyId]!!
        var rate = BigDecimal.ONE
        database.query(
            SQLQueryHelper.getCurrencyRateStatementForCurrency("?", "'now'"),
            arrayOf(currency.id.asString())
        ).use { cursor ->
            if (cursor.moveToNext()) {
                rate = BigDecimal.valueOf(cursor.getDouble(0))
            }
        }
        if (!hasSplits) {
            balance =
                if (negative) balance.subtract(transaction.Amount!!.multiply(rate)) else balance.add(
                    transaction.Amount!!.multiply(rate)
                )
        } else {
            for (split in transaction.Splits!!) {
                if (split.category == null || !categories.contains(split.category)) {
                    continue
                }
                if (projects.isNotEmpty() && !projects.contains(split.project)) {
                    continue
                }
                balance =
                    if (negative) balance!!.subtract(split.amount.multiply(rate)) else balance!!.add(
                        split.amount.multiply(rate)
                    )
            }
        }
        if (budget.balance == null || budget.balance!!.compareTo(balance) != 0) {
            budget.balance = balance
            budget.lastUpdate = currentLocalDateTime()
            database.budgetDao.update(budget)
        }
    }

    init {
        _eventsReceiver.subscribe<TransactionNotificationPair> { onTransactionNotification(it) }
        CoroutineScope(_job + Dispatchers.IO).launch {
            preferenceAccessor.yearlyDashboardValuesMonthFlow
                .collect { _yearMonth = it }
        }
    }
}
