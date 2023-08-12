package ru.alexeystarchikov.moneywallet.dashboard

import android.content.SharedPreferences
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject
import kotlin.math.pow

data class History(val previous: BigDecimal, val current: BigDecimal)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase,
    private val mSavedStateHandle: SavedStateHandle
) : ViewModel() {
    var mDayIncome = BigDecimal.ZERO
    var mDayIncomeOld = BigDecimal.ZERO
    var mDayExpense = BigDecimal.ZERO
    var mDayExpenseOld = BigDecimal.ZERO
    var mWeekIncome = BigDecimal.ZERO
    var mWeekIncomeOld = BigDecimal.ZERO
    var mWeekExpense = BigDecimal.ZERO
    var mWeekExpenseOld = BigDecimal.ZERO
    var mMonthIncome = BigDecimal.ZERO
    var mMonthIncomeOld = BigDecimal.ZERO
    var mMonthExpense = BigDecimal.ZERO
    var mMonthExpenseOld = BigDecimal.ZERO
    var mTotalBalance = BigDecimal.ZERO
    var mTotalBalanceOld = BigDecimal.ZERO
    private var mInternalCounter = 0
    private val mChangesFlow = MutableStateFlow(mInternalCounter)
    private val dailyIncomeFlow = MutableSharedFlow<BigDecimal>(1)
    private val dailyExpenseFlow = MutableSharedFlow<BigDecimal>(1)
    private val weeklyIncomeFlow = MutableSharedFlow<BigDecimal>(1)
    private val weeklyExpenseFlow = MutableSharedFlow<BigDecimal>(1)
    private val monthlyIncomeFlow = MutableSharedFlow<BigDecimal>(1)
    private val monthlyExpenseFlow = MutableSharedFlow<BigDecimal>(1)
    private val totalBalanceFlow = MutableSharedFlow<BigDecimal>(1)
    private var amountDifference = 1e-6

    private val _currentDate = mSavedStateHandle.getStateFlow(
        "Date",
        Calendar.getInstance(Locale.getDefault()).apply { resetTime() }
    ).distinctUntilChangedBy { it.timeInMillis }

    val mainCurrency
        get() = mDatabase.currencyRepo.mainCurrency
            .onEach { amountDifference = 10.0.pow(-it.digits * 2.0) }
    val changes
        get() = combine(
            mainCurrency,
            mChangesFlow,
            _currentDate
        ) { currency, _, _ -> currency }
    val dailyIncome = dailyIncomeFlow.asSharedFlow().runningHistory()
        .onEach { Log.d("dashboard", "onEach dailyIncome ${it.previous} - ${it.current}") }
    val dailyExpense = dailyExpenseFlow.asSharedFlow().runningHistory()
        .onEach { Log.d("dashboard", "onEach dailyExpense ${it.previous} - ${it.current}") }
    val weeklyIncome = weeklyIncomeFlow.asSharedFlow().runningHistory()
        .onEach { Log.d("dashboard", "onEach weeklyIncome ${it.previous} - ${it.current}") }
    val weeklyExpense = weeklyExpenseFlow.asSharedFlow().runningHistory()
        .onEach { Log.d("dashboard", "onEach weeklyExpense ${it.previous} - ${it.current}") }
    val monthlyIncome = monthlyIncomeFlow.asSharedFlow().runningHistory()
        .onEach { Log.d("dashboard", "onEach monthlyIncome ${it.previous} - ${it.current}") }
    val monthlyExpense = monthlyExpenseFlow.asSharedFlow().runningHistory()
        .onEach { Log.d("dashboard", "onEach monthlyExpense ${it.previous} - ${it.current}") }
    val totalBalance = totalBalanceFlow.asSharedFlow().runningHistory()
        .onEach { Log.d("dashboard", "onEach totalBalance ${it.previous} - ${it.current}") }

    fun noAccounts() = !mDatabase.accountDao.hasItems()

    fun triggerDate() {
        mSavedStateHandle["Date"] = Calendar.getInstance(Locale.getDefault()).apply { resetTime() }
    }

    fun readValues(preferences: SharedPreferences) {
        Log.d("dashboard", "readValues: mDayIncome=$mDayIncome")
        mDayIncomeOld = mDayIncome
        mDayIncome = BigDecimal(preferences.getString("review_day_income", "0"))
        mDayExpenseOld = mDayExpense
        mDayExpense = BigDecimal(preferences.getString("review_day_expense", "0"))
        mWeekIncomeOld = mWeekIncome
        mWeekIncome = BigDecimal(preferences.getString("review_week_income", "0"))
        mWeekExpenseOld = mWeekExpense
        mWeekExpense = BigDecimal(preferences.getString("review_week_expense", "0"))
        mMonthIncomeOld = mMonthIncome
        mMonthIncome = BigDecimal(preferences.getString("review_month_income", "0"))
        mMonthExpenseOld = mMonthExpense
        mMonthExpense = BigDecimal(preferences.getString("review_month_expense", "0"))
        mTotalBalanceOld = mTotalBalance
        mTotalBalance = BigDecimal(preferences.getString("review_total_balance", "0"))
        dailyIncomeFlow.tryEmit(mDayIncome)
        dailyExpenseFlow.tryEmit(mDayExpense)
        weeklyIncomeFlow.tryEmit(mWeekIncome)
        weeklyExpenseFlow.tryEmit(mWeekExpense)
        monthlyIncomeFlow.tryEmit(mMonthIncome)
        monthlyExpenseFlow.tryEmit(mMonthExpense)
        totalBalanceFlow.tryEmit(mTotalBalance)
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
                mDatabase.query(
                    incomesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.dayStart),
                        DateTypeConverter.toString(reviewHelper.dayEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        mDayIncomeOld = mDayIncome
                        mDayIncome = BigDecimal.valueOf(cursor.getDouble(0))
                        dailyIncomeFlow.tryEmit(BigDecimal.valueOf(cursor.getDouble(0)))
                        editor.putString("review_day_income", mDayIncome.toString())
                    }
                }
                mDatabase.query(
                    expensesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.dayStart),
                        DateTypeConverter.toString(reviewHelper.dayEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        mDayExpenseOld = mDayExpense
                        mDayExpense = BigDecimal.valueOf(cursor.getDouble(0))
                        dailyExpenseFlow.tryEmit(BigDecimal.valueOf(cursor.getDouble(0)))
                        editor.putString("review_day_expense", mDayExpense.toString())
                    }
                }
            }
            if (calendar.time.before(reviewHelper.weekStart) || calendar.time.after(reviewHelper.weekEnd)) {
                mDatabase.query(
                    incomesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.weekStart),
                        DateTypeConverter.toString(reviewHelper.weekEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        mWeekIncomeOld = mWeekIncome
                        mWeekIncome = BigDecimal.valueOf(cursor.getDouble(0))
                        weeklyIncomeFlow.tryEmit(BigDecimal.valueOf(cursor.getDouble(0)))
                        editor.putString("review_week_income", mWeekIncome.toString())
                    }
                }
                mDatabase.query(
                    expensesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.weekStart),
                        DateTypeConverter.toString(reviewHelper.weekEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        mWeekExpenseOld = mWeekExpense
                        mWeekExpense = BigDecimal.valueOf(cursor.getDouble(0))
                        weeklyExpenseFlow.tryEmit(BigDecimal.valueOf(cursor.getDouble(0)))
                        editor.putString("review_week_expense", mWeekExpense.toString())
                    }
                }
            }
            if (calendar.time.before(reviewHelper.monthStart) || calendar.time.after(reviewHelper.monthEnd)) {
                mDatabase.query(
                    incomesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.monthStart),
                        DateTypeConverter.toString(reviewHelper.monthEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        mMonthIncomeOld = mMonthIncome
                        mMonthIncome = BigDecimal.valueOf(cursor.getDouble(0))
                        monthlyIncomeFlow.tryEmit(BigDecimal.valueOf(cursor.getDouble(0)))
                        editor.putString("review_month_income", mMonthIncome.toString())
                    }
                }
                mDatabase.query(
                    expensesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.monthStart),
                        DateTypeConverter.toString(reviewHelper.monthEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        mMonthExpenseOld = mMonthExpense
                        mMonthExpense = BigDecimal.valueOf(cursor.getDouble(0))
                        monthlyExpenseFlow.tryEmit(BigDecimal.valueOf(cursor.getDouble(0)))
                        editor.putString("review_month_expense", mMonthExpense.toString())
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
            mDatabase.query(totalBalanceQuery, null).use { cursor ->
                if (cursor.moveToNext()) {
                    mTotalBalanceOld = mTotalBalance
                    mTotalBalance = BigDecimal.valueOf(cursor.getDouble(0))
                    totalBalanceFlow.tryEmit(BigDecimal.valueOf(cursor.getDouble(0)))
                    editor.putString("review_total_balance", mTotalBalance.toString())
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
        mDayIncomeOld = mDayIncome
        mDayExpenseOld = mDayExpense
        mWeekIncomeOld = mWeekIncome
        mWeekExpenseOld = mWeekExpense
        mMonthIncomeOld = mMonthIncome
        mMonthExpenseOld = mMonthExpense
        mTotalBalanceOld = mTotalBalance
        dailyIncomeFlow.resetFlow()
        dailyExpenseFlow.resetFlow()
        weeklyIncomeFlow.resetFlow()
        weeklyExpenseFlow.resetFlow()
        monthlyIncomeFlow.resetFlow()
        monthlyExpenseFlow.resetFlow()
        totalBalanceFlow.resetFlow()
    }

    private fun raiseChanges() = viewModelScope.launch {
        mChangesFlow.emit(++mInternalCounter)
    }

    private fun MutableSharedFlow<BigDecimal>.resetFlow() {
        this.asSharedFlow().replayCache.let {
            if (it.isNotEmpty())
                this.tryEmit(it.last())
        }
    }

    private fun Flow<BigDecimal>.runningHistory(): Flow<History> =
        runningFold(
            initial = History(BigDecimal.ZERO, BigDecimal.ZERO),
            operation = { accumulator, new -> History(accumulator.current, new) }
        )
//            .filter { it.previous.subtract(it.current).abs().toDouble() > amountDifference }
}
