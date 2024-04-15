package ru.alexeystarchikov.moneywallet.main_screen.dashboard.application

import android.content.SharedPreferences
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.DashboardHelper
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardValuesState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.History.Companion.mutateWith
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject
import kotlin.math.pow

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase,
    private val mSavedStateHandle: SavedStateHandle,
    private val preferenceAccessor: PreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage
) : ViewModel() {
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
        LocalDate.now()
    )

    val mainCurrency
        get() = mDatabase.currencyRepo.mainCurrency
            .onEach { amountDifference = 10.0.pow(-it.digits * 2.0) }
    val changes
        get() = combine(
            mainCurrency,
            _currentDate
        ) { currency, _ -> currency }
            .onEach { it.setPreserveDecimals(preferenceAccessor.preserveDecimals) }

    val totalValues = changes
        .flatMapLatest { currency ->
            dashboardStorage.data//.debounce(800)
                .runningFold(
                    initial = DashboardValuesState.Empty.copy(
                        currency = currency,
                        showAnnualValue = appPreferenceAccessor.yearlyDashboardValues
                    ),
                    operation = { accumulator, new ->
                        DashboardValuesState(
                            dailyIncome = accumulator.dailyIncome.mutateWith(new.dailyIncome),
                            dailyExpense = accumulator.dailyExpense.mutateWith(new.dailyExpense),
                            weeklyIncome = accumulator.weeklyIncome.mutateWith(new.weeklyIncome),
                            weeklyExpense = accumulator.weeklyExpense.mutateWith(new.weeklyExpense),
                            monthlyIncome = accumulator.monthlyIncome.mutateWith(new.monthlyIncome),
                            monthlyExpense = accumulator.monthlyExpense.mutateWith(new.monthlyExpense),
                            yearlyIncome = accumulator.yearlyIncome.mutateWith(new.yearlyIncome),
                            yearlyExpense = accumulator.yearlyExpense.mutateWith(new.yearlyExpense),
                            total = accumulator.total.mutateWith(new.total),
                            currency = currency,
                            showAnnualValue = appPreferenceAccessor.yearlyDashboardValues
                        )
                    }
                )
        }
        //.debounce(800)
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            DashboardValuesState.Empty.copy(showAnnualValue = appPreferenceAccessor.yearlyDashboardValues)
        )

    fun noAccounts() = !mDatabase.accountDao.hasItems()

    fun triggerDate() {
        mSavedStateHandle["Date"] = LocalDate.now()
    }

    fun updateValues(preferences: SharedPreferences) {
        val calendar = Calendar.getInstance(Locale.getDefault())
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
}
