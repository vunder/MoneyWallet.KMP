package ru.alexeystarchikov.moneywallet.services

import androidx.preference.PreferenceManager
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper
import ru.alexeystarchikov.moneywallet.helpers.DashboardHelper
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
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
import java.util.Calendar
import java.util.Locale

class TransactionsWatcherService(
    private val mApp: App,
    private val mDatabase: MoneyWalletDatabase,
    private val preferenceAccessor: ApplicationPreferenceAccessor
) {
    private var mEventsReceiver = EventsReceiver()

    fun destroy() {
        mEventsReceiver.unsubscribe()
    }

    private fun onTransactionNotification(pair: TransactionNotificationPair) {
        if (pair.first != null) {
            processTransactionForReview(pair.first, true)
            processTransactionForBudgets(pair.first, true)
        }
        if (pair.second != null) {
            processTransactionForReview(pair.second, false)
            processTransactionForBudgets(pair.second, false)
        }
    }

    private fun processTransactionForReview(
        transactionNotification: TransactionNotification?,
        negative: Boolean
    ) {
        doProcessTransactionForReview(
            transactionNotification!!.Transaction,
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

    private fun doProcessTransactionForReview(
        transaction: TransactionNotificationModel?,
        isTransfer: Boolean,
        negative: Boolean
    ) {
        if (transaction!!.Amount!!.compareTo(BigDecimal.ZERO) == 0 ||
            !mDatabase.accountDao.isConsidered(transaction.Account!!.id)
        ) {
            return
        }
        var amount = transaction.Amount
        val currency =
            mDatabase.currencyDao.getForAccount(transaction.Account!!.id) ?: Currency.UNKNOWN
        if (!currency.isMain) {
            val cursor = mDatabase.query(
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
        val preferences = PreferenceManager.getDefaultSharedPreferences(mApp)
        if (preferences.contains("review_total_balance")) {
            val positiveAmount = amount!! > BigDecimal.ZERO
            val reviewHelper = DashboardHelper(preferenceAccessor.yearlyDashboardValuesMonth)
            val editor = preferences.edit()
            if (!isTransfer) {
                var dayIncome = BigDecimal(preferences.getString("review_day_income", "0"))
                var dayExpense = BigDecimal(preferences.getString("review_day_expense", "0"))
                var weekIncome = BigDecimal(preferences.getString("review_week_income", "0"))
                var weekExpense = BigDecimal(preferences.getString("review_week_expense", "0"))
                var monthIncome = BigDecimal(preferences.getString("review_month_income", "0"))
                var monthExpense = BigDecimal(preferences.getString("review_month_expense", "0"))
                var yearIncome = BigDecimal(preferences.getString("review_year_income", "0"))
                var yearExpense = BigDecimal(preferences.getString("review_year_expense", "0"))
                //Day
                if (transaction.Date!!.after(reviewHelper.dayStart) && transaction.Date!!.before(
                        reviewHelper.dayEnd
                    )
                ) {
                    if (positiveAmount) {
                        dayIncome =
                            if (negative) dayIncome.subtract(amount) else dayIncome.add(amount)
                        editor.putString("review_day_income", dayIncome.toString())
                    } else {
                        dayExpense =
                            if (negative) dayExpense.subtract(amount) else dayExpense.add(amount)
                        editor.putString("review_day_expense", dayExpense.toString())
                    }
                }
                //Week
                if (transaction.Date!!.after(reviewHelper.weekStart) && transaction.Date!!.before(
                        reviewHelper.weekEnd
                    )
                ) {
                    if (positiveAmount) {
                        weekIncome =
                            if (negative) weekIncome.subtract(amount) else weekIncome.add(amount)
                        editor.putString("review_week_income", weekIncome.toString())
                    } else {
                        weekExpense =
                            if (negative) weekExpense.subtract(amount) else weekExpense.add(amount)
                        editor.putString("review_week_expense", weekExpense.toString())
                    }
                }
                //Month
                if (transaction.Date!!.after(reviewHelper.monthStart) && transaction.Date!!.before(
                        reviewHelper.monthEnd
                    )
                ) {
                    if (positiveAmount) {
                        monthIncome =
                            if (negative) monthIncome.subtract(amount) else monthIncome.add(amount)
                        editor.putString("review_month_income", monthIncome.toString())
                    } else {
                        monthExpense =
                            if (negative) monthExpense.subtract(amount) else monthExpense.add(amount)
                        editor.putString("review_month_expense", monthExpense.toString())
                    }
                }
                //Year
                if (transaction.Date!!.after(reviewHelper.yearStart)
                    && transaction.Date!!.before(reviewHelper.yearEnd)
                ) {
                    if (positiveAmount) {
                        yearIncome =
                            if (negative) yearIncome.subtract(amount) else yearIncome.add(amount)
                        editor.putString("review_year_income", yearIncome.toString())
                    } else {
                        yearExpense =
                            if (negative) yearExpense.subtract(amount) else yearExpense.add(amount)
                        editor.putString("review_year_expense", yearExpense.toString())
                    }
                }
            }
            //Total balance
            var totalBalance = BigDecimal(preferences.getString("review_total_balance", "0"))
            totalBalance = if (negative) totalBalance.subtract(amount) else totalBalance.add(amount)
            editor.putString("review_total_balance", totalBalance.toString())
            editor.apply()
        }
    }

    private fun processTransactionForBudgets(
        notification: TransactionNotification?,
        negative: Boolean
    ) {
        if (notification!!.Transaction!!.Amount!!.compareTo(BigDecimal.ZERO) == 0 ||
            !notification.Transaction!!.Account!!.isConsiderBalance
        ) {
            return
        }
        val budgets = mDatabase.budgetDao.all
        for (budget in budgets) {
            val budgetTypeHelper = BudgetTypeHelper(budget.type, budget.startDate, budget.endDate)
            if (notification.Transaction!!.Date!! >= budgetTypeHelper.dateStart &&
                notification.Transaction!!.Date!! < budgetTypeHelper.dateEnd
            ) {
                val categories = mDatabase.budgetDao.getCategories(budget.id)
                val accounts = mDatabase.budgetDao.getAccounts(budget.id)
                val projects = mDatabase.budgetDao.getProjects(budget.id).toMutableList()
                if (mDatabase.budgetDao.hasNullProject(budget.id) && !projects.contains(null)) {
                    projects.add(null)
                }
                val receivers = mDatabase.budgetDao.getReceivers(budget.id).toMutableList()
                if (mDatabase.budgetDao.hasNullReceiver(budget.id) && !receivers.contains(null)) {
                    receivers.add(null)
                }
                doProcessTransactionForBudgets(
                    budget, notification.Transaction, categories, accounts,
                    projects, receivers, negative
                )
                if (notification.OtherTransaction != null) {
                    doProcessTransactionForBudgets(
                        budget, notification.OtherTransaction, categories, accounts,
                        projects, receivers, negative
                    )
                }
            }
        }
    }

    private fun doProcessTransactionForBudgets(
        budget: Budget,
        transaction: TransactionNotificationModel?,
        categories: List<Category>, accounts: List<Account>,
        projects: List<Project?>, receivers: List<Receiver?>,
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
        var balance = budget.balance
        val budgetTypeHelper = BudgetTypeHelper(budget.type, budget.startDate, budget.endDate)
        if (balance == null || budget.lastUpdate == null || budgetTypeHelper.dateStart > budget.lastUpdate || budgetTypeHelper.dateEnd <= budget.lastUpdate) {
            balance = BudgetBalanceHelper.getBudgetBalance(budget, mDatabase)
        }
        val currency = mDatabase.currencyDao[transaction.Account!!.currencyId]!!
        var rate = BigDecimal.ONE
        mDatabase.query(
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
                if (split.Category == null || !categories.contains(split.Category!!)) {
                    continue
                }
                if (projects.isNotEmpty() && !projects.contains(split.Project)) {
                    continue
                }
                balance =
                    if (negative) balance!!.subtract(split.Amount!!.multiply(rate)) else balance!!.add(
                        split.Amount!!.multiply(rate)
                    )
            }
        }
        if (budget.balance == null || budget.balance!!.compareTo(balance) != 0) {
            budget.balance = balance
            budget.lastUpdate = Calendar.getInstance(Locale.getDefault()).time
            mDatabase.budgetDao.update(budget)
        }
    }

    init {
        mEventsReceiver.subscribe<TransactionNotificationPair> { onTransactionNotification(it) }
    }
}
