package ru.alexeystarchikov.moneywallet.dashboard

import android.content.SharedPreferences
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.DashboardHelper
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject
import kotlin.math.pow
import kotlin.time.Duration.Companion.milliseconds

data class History(val previous: BigDecimal, val current: BigDecimal, val init: Boolean = false)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase,
    private val mSavedStateHandle: SavedStateHandle,
    private val preferenceAccessor: PreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor
) : ViewModel() {
    private var mInternalCounter = 0
    private val mChangesFlow = MutableStateFlow(mInternalCounter)
    private val dailyIncomeFlow = MutableSharedFlow<BigDecimal>(1)
    private val dailyExpenseFlow = MutableSharedFlow<BigDecimal>(1)
    private val weeklyIncomeFlow = MutableSharedFlow<BigDecimal>(1)
    private val weeklyExpenseFlow = MutableSharedFlow<BigDecimal>(1)
    private val monthlyIncomeFlow = MutableSharedFlow<BigDecimal>(1)
    private val monthlyExpenseFlow = MutableSharedFlow<BigDecimal>(1)
    private val yearlyIncomeFlow = MutableSharedFlow<BigDecimal>(1)
    private val yearlyExpenseFlow = MutableSharedFlow<BigDecimal>(1)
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
            .onEach { it.setPreserveDecimals(preferenceAccessor.preserveDecimals) }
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
    val yearlyIncome = yearlyIncomeFlow.asSharedFlow().runningHistory()
        .onEach { Log.d("dashboard", "onEach yearIncome ${it.previous} - ${it.current}") }
    val yearlyExpense = yearlyExpenseFlow.asSharedFlow().runningHistory()
        .onEach { Log.d("dashboard", "onEach yearExpense ${it.previous} - ${it.current}") }
    val totalBalance = totalBalanceFlow.asSharedFlow().runningHistory()
        .onEach { Log.d("dashboard", "onEach totalBalance ${it.previous} - ${it.current}") }

    fun noAccounts() = !mDatabase.accountDao.hasItems()

    fun triggerDate() {
        mSavedStateHandle["Date"] = Calendar.getInstance(Locale.getDefault()).apply { resetTime() }
    }

    fun readValues(preferences: SharedPreferences) {
        dailyIncomeFlow.tryEmit(BigDecimal(preferences.getString("review_day_income", "0")))
        dailyExpenseFlow.tryEmit(BigDecimal(preferences.getString("review_day_expense", "0")))
        weeklyIncomeFlow.tryEmit(BigDecimal(preferences.getString("review_week_income", "0")))
        weeklyExpenseFlow.tryEmit(BigDecimal(preferences.getString("review_week_expense", "0")))
        monthlyIncomeFlow.tryEmit(BigDecimal(preferences.getString("review_month_income", "0")))
        monthlyExpenseFlow.tryEmit(BigDecimal(preferences.getString("review_month_expense", "0")))
        yearlyIncomeFlow.tryEmit(BigDecimal(preferences.getString("review_year_income", "0")))
        yearlyExpenseFlow.tryEmit(BigDecimal(preferences.getString("review_year_expense", "0")))
        totalBalanceFlow.tryEmit(BigDecimal(preferences.getString("review_total_balance", "0")))
    }

    fun updateValues(preferences: SharedPreferences) {
        val calendar = Calendar.getInstance(Locale.getDefault())
        if (preferences.contains("review_last_update_date")) {
            calendar.timeInMillis = preferences.getLong("review_last_update_date", 0)
        } else {
            calendar.timeInMillis = preferences.getLong("review_last_update_date", 0)
            calendar[1900, 0] = 0
        }
        val reviewHelper = DashboardHelper(appPreferenceAccessor.yearlyDashboardValuesMonth)
        if (calendar.time.before(reviewHelper.dayStart)
            || calendar.time.after(reviewHelper.dayEnd)
            || calendar.time.before(reviewHelper.weekStart)
            || calendar.time.after(reviewHelper.weekEnd)
            || calendar.time.before(reviewHelper.monthStart)
            || calendar.time.after(reviewHelper.monthEnd)
            || calendar.time.before(reviewHelper.yearStart)
            || calendar.time.after(reviewHelper.yearEnd)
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
                        val value = BigDecimal.valueOf(cursor.getDouble(0))
                        dailyIncomeFlow.tryEmit(value)
                        editor.putString("review_day_income", value.toString())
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
                        val value = BigDecimal.valueOf(cursor.getDouble(0))
                        dailyExpenseFlow.tryEmit(value)
                        editor.putString("review_day_expense", value.toString())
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
                        val value = BigDecimal.valueOf(cursor.getDouble(0))
                        weeklyIncomeFlow.tryEmit(value)
                        editor.putString("review_week_income", value.toString())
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
                        val value = BigDecimal.valueOf(cursor.getDouble(0))
                        weeklyExpenseFlow.tryEmit(value)
                        editor.putString("review_week_expense", value.toString())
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
                        val value = BigDecimal.valueOf(cursor.getDouble(0))
                        monthlyIncomeFlow.tryEmit(value)
                        editor.putString("review_month_income", value.toString())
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
                        val value = BigDecimal.valueOf(cursor.getDouble(0))
                        monthlyExpenseFlow.tryEmit(value)
                        editor.putString("review_month_expense", value.toString())
                    }
                }
            }
            if (calendar.time.before(reviewHelper.yearStart) || calendar.time.after(reviewHelper.yearEnd)) {
                mDatabase.query(
                    incomesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.yearStart),
                        DateTypeConverter.toString(reviewHelper.yearEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        val value = BigDecimal.valueOf(cursor.getDouble(0))
                        yearlyIncomeFlow.tryEmit(value)
                        editor.putString("review_year_income", value.toString())
                    }
                }
                mDatabase.query(
                    expensesQuery.toString(),
                    arrayOf(
                        DateTypeConverter.toString(reviewHelper.yearStart),
                        DateTypeConverter.toString(reviewHelper.yearEnd)
                    )
                ).use { cursor ->
                    if (cursor.moveToNext()) {
                        val value = BigDecimal.valueOf(cursor.getDouble(0))
                        yearlyExpenseFlow.tryEmit(value)
                        editor.putString("review_year_expense", value.toString())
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
                    val value = BigDecimal.valueOf(cursor.getDouble(0))
                    totalBalanceFlow.tryEmit(value)
                    editor.putString("review_total_balance", value.toString())
                }
            }
            editor.putLong(
                "review_last_update_date",
                Calendar.getInstance(Locale.getDefault()).timeInMillis
            )
                .apply()

//            raiseChanges()
        }
    }

    fun resetChanges() {
        dailyIncomeFlow.resetFlow()
        dailyExpenseFlow.resetFlow()
        weeklyIncomeFlow.resetFlow()
        weeklyExpenseFlow.resetFlow()
        monthlyIncomeFlow.resetFlow()
        monthlyExpenseFlow.resetFlow()
        yearlyIncomeFlow.resetFlow()
        yearlyExpenseFlow.resetFlow()
        totalBalanceFlow.resetFlow()
    }

    fun raiseChanges() = viewModelScope.launch {
        Log.d("dashboard", "raiseChanges")
        mChangesFlow.emit(++mInternalCounter)
    }

    val showAnnualValues = appPreferenceAccessor.yearlyDashboardValuesFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, appPreferenceAccessor.yearlyDashboardValues)

    private fun MutableSharedFlow<BigDecimal>.resetFlow() {
        this.asSharedFlow().replayCache.let {
            if (it.isNotEmpty())
                this.tryEmit(it.last())
        }
    }

    private fun Flow<BigDecimal>.runningHistory(): Flow<History> =
        runningFold(
            initial = History(BigDecimal.ZERO, BigDecimal.ZERO, true),
            operation = { accumulator, new ->
                History(
                    accumulator.current,
                    new,
                    accumulator.init && accumulator.previous == BigDecimal.ZERO && accumulator.current == BigDecimal.ZERO
                )
            }
        )
            .debounce(150.milliseconds)
//            .filter { it.previous.subtract(it.current).abs().toDouble() > amountDifference }
}
