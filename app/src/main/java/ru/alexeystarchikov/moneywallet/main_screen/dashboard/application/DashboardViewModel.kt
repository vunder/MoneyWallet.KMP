package ru.alexeystarchikov.moneywallet.main_screen.dashboard.application

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.DashboardHelper
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardValuesState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.History.Companion.mutateWith
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase,
    private val mSavedStateHandle: SavedStateHandle,
    private val preferenceAccessor: PreferenceAccessor,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage
) : ViewModel() {
    private val _valuesState = MutableStateFlow(DashboardValuesState.Empty)
    private val _currentDate = mSavedStateHandle.getStateFlow(
        "Date",
        LocalDate.now()
    ).onEach { Log.d("ViewModel", "DashboardViewModel _currentDate=$it") }

    private val _valuesResetFlow =
        combine(_currentDate, appPreferenceAccessor.yearlyDashboardValuesMonthFlow)
        { _, _ -> updateValues(forceUpdate = false) }

    private val _initialDashboardState = combine(
        mDatabase.currencyRepo.mainCurrency,
        transactionPreferenceAccessor.preserveDecimalsFlow,
        appPreferenceAccessor.yearlyDashboardValuesFlow
    ) { currency, preserveDecimals, showYearlyValues ->
        currency.setPreserveDecimals(preserveDecimals)
        _valuesState.value.copy(
            currency = currency,
            showAnnualValue = showYearlyValues
        )
    }
        .flatMapLatest { state -> _valuesResetFlow.map { state } }
        .map { state ->
            val calendar = Calendar.getInstance(Locale.getDefault())
            val dailyText =
                SimpleDateFormat("dd MMM", Locale.getDefault()).format(calendar.time)
            val monthlyText =
                SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(calendar.time)
            val yearlyText =
                SimpleDateFormat("yyyy", Locale.getDefault()).format(calendar.time)

            state.copy(
                dailyTitle = dailyText,
                weekNumber = calendar[Calendar.WEEK_OF_YEAR],
                monthTitle = monthlyText,
                yearlyTitle = yearlyText
            )
        }

    val totalValues = _initialDashboardState
        .flatMapLatest { state ->
            dashboardStorage.data
                .map {
                    if (it == null) {
                        updateValues(forceUpdate = true)
                    }
                    it
                }
                .filterNotNull()
                .runningFold(
                    initial = state,
                    operation = { accumulator, new ->
                        accumulator.copy(
                            dailyIncome = accumulator.dailyIncome.mutateWith(
                                new.dailyIncome,
                                new.isNew
                            ),
                            dailyExpense = accumulator.dailyExpense.mutateWith(
                                new.dailyExpense,
                                new.isNew
                            ),
                            weeklyIncome = accumulator.weeklyIncome.mutateWith(
                                new.weeklyIncome,
                                new.isNew
                            ),
                            weeklyExpense = accumulator.weeklyExpense.mutateWith(
                                new.weeklyExpense,
                                new.isNew
                            ),
                            monthlyIncome = accumulator.monthlyIncome.mutateWith(
                                new.monthlyIncome,
                                new.isNew
                            ),
                            monthlyExpense = accumulator.monthlyExpense.mutateWith(
                                new.monthlyExpense,
                                new.isNew
                            ),
                            yearlyIncome = accumulator.yearlyIncome.mutateWith(
                                new.yearlyIncome,
                                new.isNew
                            ),
                            yearlyExpense = accumulator.yearlyExpense.mutateWith(
                                new.yearlyExpense,
                                new.isNew
                            ),
                            total = accumulator.total.mutateWith(new.total, new.isNew)
                        )
                    }
                )
                .onEach { _valuesState.update { it } }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            DashboardValuesState.Empty.copy(showAnnualValue = appPreferenceAccessor.yearlyDashboardValues)
        )

    fun noAccounts() = !mDatabase.accountDao.hasItems()

    fun triggerDate() {
        mSavedStateHandle["Date"] = LocalDate.now()
    }

    fun needAskScheduleExecution() = preferenceAccessor.scheduledTransactionExecution

    private suspend fun updateValues(forceUpdate: Boolean) {
        dashboardStorage.update { accessor ->
            val calendar = Calendar.getInstance(Locale.getDefault())
            calendar.timeInMillis = 0//accessor.lastUpdateDate
            val reviewHelper = DashboardHelper(appPreferenceAccessor.yearlyDashboardValuesMonth)
            if (forceUpdate
                || calendar.time.before(reviewHelper.dayStart)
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
                if (forceUpdate
                    || calendar.time.before(reviewHelper.dayStart)
                    || calendar.time.after(reviewHelper.dayEnd)
                ) {
                    mDatabase.query(
                        incomesQuery.toString(),
                        arrayOf(
                            DateTypeConverter.toString(reviewHelper.dayStart),
                            DateTypeConverter.toString(reviewHelper.dayEnd)
                        )
                    ).use { cursor ->
                        if (cursor.moveToNext()) {
                            val value = BigDecimal.valueOf(cursor.getDouble(0))
                            accessor.updateDailyIncome { value }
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
                            accessor.updateDailyExpense { value }
                        }
                    }
                }
                if (forceUpdate
                    || calendar.time.before(reviewHelper.weekStart)
                    || calendar.time.after(reviewHelper.weekEnd)
                ) {
                    mDatabase.query(
                        incomesQuery.toString(),
                        arrayOf(
                            DateTypeConverter.toString(reviewHelper.weekStart),
                            DateTypeConverter.toString(reviewHelper.weekEnd)
                        )
                    ).use { cursor ->
                        if (cursor.moveToNext()) {
                            val value = BigDecimal.valueOf(cursor.getDouble(0))
                            accessor.updateWeeklyIncome { value }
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
                            accessor.updateWeeklyExpense { value }
                        }
                    }
                }
                if (forceUpdate
                    || calendar.time.before(reviewHelper.monthStart)
                    || calendar.time.after(reviewHelper.monthEnd)
                ) {
                    mDatabase.query(
                        incomesQuery.toString(),
                        arrayOf(
                            DateTypeConverter.toString(reviewHelper.monthStart),
                            DateTypeConverter.toString(reviewHelper.monthEnd)
                        )
                    ).use { cursor ->
                        if (cursor.moveToNext()) {
                            val value = BigDecimal.valueOf(cursor.getDouble(0))
                            accessor.updateMonthlyIncome { value }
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
                            accessor.updateMonthlyExpense { value }
                        }
                    }
                }
                if (forceUpdate
                    || calendar.time.before(reviewHelper.yearStart)
                    || calendar.time.after(reviewHelper.yearEnd)
                ) {
                    mDatabase.query(
                        incomesQuery.toString(),
                        arrayOf(
                            DateTypeConverter.toString(reviewHelper.yearStart),
                            DateTypeConverter.toString(reviewHelper.yearEnd)
                        )
                    ).use { cursor ->
                        if (cursor.moveToNext()) {
                            val value = BigDecimal.valueOf(cursor.getDouble(0))
                            accessor.updateYearlyIncome { value }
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
                            accessor.updateYearlyExpense { value }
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
                        accessor.updateTotal { value }
                    }
                }
            }
        }
    }
}
