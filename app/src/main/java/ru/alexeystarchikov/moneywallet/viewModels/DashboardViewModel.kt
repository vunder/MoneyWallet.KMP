package ru.alexeystarchikov.moneywallet.viewModels

import android.content.SharedPreferences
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

    val mainCurrency = mDatabase.currencyDao.mainCurrency()
    val changes = combine(
        mainCurrency,
        mChangesFlow
    ) { currency, _ -> currency }

    val schedule = flow {
        val calendar = Calendar.getInstance(Locale.getDefault()).apply { resetTime() }
        calendar.add(Calendar.DATE, 2)
        emit(DateTypeConverter.toString(calendar.time))
    }.flatMapLatest { date ->
        combine(
            mDatabase.scheduledTransactionDao.latestScheduleDetails(date),
            mDatabase.scheduledTransactionDao.latestScheduleTransferDetails(date),
            mDatabase.currencyDao.observeAll(),
            mDatabase.currencyRateDao.latestRates()
        ) { details, otherDetails, currencies, rates ->
            details.filter { it.otherTransaction != null }
                .forEach { item ->
                    otherDetails.firstOrNull { o -> o.transaction.otherTransactionId == item.transaction.id }
                        ?.let { otherItem ->
                            item.otherAccount = otherItem.account
                            item.otherReceiver = otherItem.receiver
                            item.otherCategory = otherItem.category
                            item.otherProject = otherItem.project
                        }
                }
            val mainCurrency = currencies.first { it.isMain }
            details.forEach { item ->
                item.currency =
                    currencies.firstOrNull { it.id == item.account?.currencyId }
                        ?: mainCurrency
                item.rate =
                    rates.firstOrNull { rate -> rate.parentCurrencyId == item.currency?.id }?.rate
                        ?: 1.0
            }

            details
        }
            .onEach {
                mDatabase.query(
                    "SELECT ScheduleID, EXISTS(SELECT SplitID FROM ScheduledSplit WHERE ParentTransactionScheduleID=ScheduleID) FROM ScheduledTransaction WHERE Type<>0",
                    null
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getUUID(0)
                        it.firstOrNull { item -> item.transaction.id == id }?.hasSplits =
                            cursor.getInt(1) > 0
                    }
                }
            }
    }

    private fun raiseChanges() = viewModelScope.launch {
        mChangesFlow.emit(++mInternalCounter)
    }

    fun noAccounts() = !mDatabase.accountDao.hasItems()

    fun readValues(preferences: SharedPreferences) {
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
    }
}
