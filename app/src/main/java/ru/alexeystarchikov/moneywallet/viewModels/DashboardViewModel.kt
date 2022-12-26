package ru.alexeystarchikov.moneywallet.viewModels

import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class DashboardViewModel @Inject constructor(
    private val _database: MoneyWalletDatabase
) : ViewModel() {
    var _dayIncome = BigDecimal.ZERO
    var _dayIncomeOld = BigDecimal.ZERO
    var _dayExpense = BigDecimal.ZERO
    var _dayExpenseOld = BigDecimal.ZERO
    var _weekIncome = BigDecimal.ZERO
    var _weekIncomeOld = BigDecimal.ZERO
    var _weekExpense = BigDecimal.ZERO
    var _weekExpenseOld = BigDecimal.ZERO
    var _monthIncome = BigDecimal.ZERO
    var _monthIncomeOld = BigDecimal.ZERO
    var _monthExpense = BigDecimal.ZERO
    var _monthExpenseOld = BigDecimal.ZERO
    var _totalBalance = BigDecimal.ZERO
    var _totalBalanceOld = BigDecimal.ZERO
    private var _internalCounter = 0
    private val _changesFlow = MutableStateFlow(_internalCounter)

    val changes = combine(
        _database.currencyDao.mainCurrency(),
        _changesFlow
    ) { currency, _ -> currency }

    private fun raiseChanges() = viewModelScope.launch {
        _changesFlow.emit(++_internalCounter)
    }

    fun readValues(preferences: SharedPreferences) {
        _dayIncomeOld = _dayIncome
        _dayIncome = BigDecimal(preferences.getString("review_day_income", "0"))
        _dayExpenseOld = _dayExpense
        _dayExpense = BigDecimal(preferences.getString("review_day_expense", "0"))
        _weekIncomeOld = _weekIncome
        _weekIncome = BigDecimal(preferences.getString("review_week_income", "0"))
        _weekExpenseOld = _weekExpense
        _weekExpense = BigDecimal(preferences.getString("review_week_expense", "0"))
        _monthIncomeOld = _monthIncome
        _monthIncome = BigDecimal(preferences.getString("review_month_income", "0"))
        _monthExpenseOld = _monthExpense
        _monthExpense = BigDecimal(preferences.getString("review_month_expense", "0"))
        _totalBalanceOld = _totalBalance
        _totalBalance = BigDecimal(preferences.getString("review_total_balance", "0"))
    }

    fun updateValues(preferences: SharedPreferences) {
        val calendar = Calendar.getInstance(Locale.getDefault())
        if (preferences.contains("review_last_update_date")) {
            calendar.timeInMillis = preferences.getLong("review_last_update_date", 0)
        } else {
            calendar.timeInMillis = preferences.getLong("review_last_update_date", 0)
            calendar[1900, 0] = 0
        }
        val reviewHelper = DashboardHelper()
        if (calendar.time.before(reviewHelper.dayStart) ||
            calendar.time.after(reviewHelper.dayEnd) ||
            calendar.time.before(reviewHelper.weekStart) ||
            calendar.time.after(reviewHelper.weekEnd) ||
            calendar.time.before(reviewHelper.monthStart) ||
            calendar.time.after(reviewHelper.monthEnd)
        ) {
            val incomesQuery = StringBuilder()
                .append("SELECT total(\"Transaction\".Amount * (")
                .append(SQLQueryHelper.currencyRateStatement)
                .append(")) FROM \"Transaction\" JOIN Account ON AccountID=AccountAccountID WHERE (Date>=?) AND (Date<?) AND (ConsiderBalance=1) AND (OtherTransactionTransactionID IS NULL) AND (Amount > 0)")
            val expensesQuery = StringBuilder()
                .append("SELECT total(\"Transaction\".Amount * (")
                .append(SQLQueryHelper.currencyRateStatement)
                .append(")) FROM \"Transaction\" JOIN Account ON AccountID=AccountAccountID WHERE (Date>=?) AND (Date<?) AND (ConsiderBalance=1) AND (OtherTransactionTransactionID IS NULL) AND (Amount < 0)")
            val editor = preferences.edit()
            if (calendar.time.before(reviewHelper.dayStart) || calendar.time.after(reviewHelper.dayEnd)) {
                _database.query(
                    incomesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.dayStart),
                        DateTypeConverter.toString(reviewHelper.dayEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        _dayIncomeOld = _dayIncome
                        _dayIncome = BigDecimal.valueOf(cursor.getDouble(0))
                        editor.putString("review_day_income", _dayIncome.toString())
                    }
                }
                _database.query(
                    expensesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.dayStart),
                        DateTypeConverter.toString(reviewHelper.dayEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        _dayExpenseOld = _dayExpense
                        _dayExpense = BigDecimal.valueOf(cursor.getDouble(0))
                        editor.putString("review_day_expense", _dayExpense.toString())
                    }
                }
            }
            if (calendar.time.before(reviewHelper.weekStart) || calendar.time.after(reviewHelper.weekEnd)) {
                _database.query(
                    incomesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.weekStart),
                        DateTypeConverter.toString(reviewHelper.weekEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        _weekIncomeOld = _weekIncome
                        _weekIncome = BigDecimal.valueOf(cursor.getDouble(0))
                        editor.putString("review_week_income", _weekIncome.toString())
                    }
                }
                _database.query(
                    expensesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.weekStart),
                        DateTypeConverter.toString(reviewHelper.weekEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        _weekExpenseOld = _weekExpense
                        _weekExpense = BigDecimal.valueOf(cursor.getDouble(0))
                        editor.putString("review_week_expense", _weekExpense.toString())
                    }
                }
            }
            if (calendar.time.before(reviewHelper.monthStart) || calendar.time.after(reviewHelper.monthEnd)) {
                _database.query(
                    incomesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.monthStart),
                        DateTypeConverter.toString(reviewHelper.monthEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        _monthIncomeOld = _monthIncome
                        _monthIncome = BigDecimal.valueOf(cursor.getDouble(0))
                        editor.putString("review_month_income", _monthIncome.toString())
                    }
                }
                _database.query(
                    expensesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.monthStart),
                        DateTypeConverter.toString(reviewHelper.monthEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        _monthExpenseOld = _monthExpense
                        _monthExpense = BigDecimal.valueOf(cursor.getDouble(0))
                        editor.putString("review_month_expense", _monthExpense.toString())
                    }
                }
            }
            //Total amount
            val totalBalanceQuery = "SELECT total(Amount * (" +
                    SQLQueryHelper.getCurrencyRateStatementForCurrency(
                        "CurrencyCurrencyID",
                        "'now'"
                    ) +
                    ")) FROM " +
                    "(SELECT AccountAccountID, total(Amount) AS \"Amount\", Account.CurrencyCurrencyID AS CurrencyCurrencyID FROM \"Transaction\" " +
                    "INNER JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID " +
                    "WHERE Account.ConsiderBalance=1 " +
                    "GROUP BY AccountAccountID)"
            _database.query(totalBalanceQuery, null).use { cursor ->
                if (cursor.moveToNext()) {
                    _totalBalanceOld = _totalBalance
                    _totalBalance = BigDecimal.valueOf(cursor.getDouble(0))
                    editor.putString("review_total_balance", _totalBalance.toString())
                }
            }
            editor.putLong(
                "review_last_update_date",
                Calendar.getInstance(Locale.getDefault()).timeInMillis
            )
                .apply()

            raiseChanges()
        }
    }

    fun resetChanges() {
        _dayIncomeOld = _dayIncome
        _dayExpenseOld = _dayExpense
        _weekIncomeOld = _weekIncome
        _weekExpenseOld = _weekExpense
        _monthIncomeOld = _monthIncome
        _monthExpenseOld = _monthExpense
        _totalBalanceOld = _totalBalance
    }
}
