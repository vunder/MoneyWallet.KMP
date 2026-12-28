package ru.alexeystarchikov.moneywallet.main_screen.budgets.application

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.format.DayOfWeekNames
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.saveBudgetDeleted
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.toFloat
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.format
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.SqlTableNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@Immutable
@OptIn(ExperimentalCoroutinesApi::class)
class BudgetsViewModel(
    private val database: IMoneyWalletDatabase,
    private val preferenceAccessor: ApplicationPreferenceAccessor,
    private val platform: Platform,
    transactionPreferences: TransactionPreferenceAccessor
) : ViewModel() {
    private val weeklyDateFormat = LocalDateTime.Format {
        dayOfWeek(DayOfWeekNames(currentPlatform.getShortWeekNames()))
    }
    private val monthlyDateFormat = LocalDateTime.Format {
        day()
        char('.')
        monthNumber()
    }
    private val yearlyDateFormat = LocalDateTime.Format {
        monthName(MonthNames(currentPlatform.getMonthNames()))
    }
    private val oneTimeDateFormat = LocalDateTime.Format {
        day()
        char('.')
        monthNumber()
        char('.')
        year()
    }

    private val _tableNotification = MutableStateFlow(0)
    private val triggerFlow = merge(flowOf(1), _tableNotification)
    private val sourceBudgetsFlow = triggerFlow.flatMapLatest { database.budgetDao.allObservable }

    private val _budgetsFlow = combine(
        sourceBudgetsFlow,
        database.currencyRepo.mainCurrency,
        transactionPreferences.preserveDecimalsFlow
    ) { budgets, currency, preserveDecimals ->
        val today = currentLocalDateTime().date.atTime(0, 0)
        budgets.map { budget ->
            val helper = BudgetTypeHelper(budget)
            // Updating if
            //  - no balance value
            //  - last time update is not in the interval of the budget
            //  - did not update today (budget period could be ahead of "today",
            //    then we will always skip this budget. To avoid this - checking for "today's" update)
            if (budget.lastUpdate != null && budget.lastUpdate!! < helper.dateStart && budget.lastUpdate!! < today
                || budget.balance == null
            ) {
                if (updateBalance(budget))
                    return@map BudgetUiModel.Empty
            }

            val dateFormat = when (budget.type) {
                BudgetType.Weekly -> weeklyDateFormat
                BudgetType.Monthly -> monthlyDateFormat
                BudgetType.Yearly -> yearlyDateFormat
                BudgetType.OneTime -> oneTimeDateFormat
            }
            val text =
                "${dateFormat.format(helper.dateStart)} - ${dateFormat.format(helper.budgetDateEnd)}"
            val progress =
                if (budget.balance != null && budget.limit.compareTo(BigDecimal.ZERO) != 0) {
                    budget.balance!!
                        .divide(budget.limit)
                        .abs()
                        .toFloat()
                } else {
                    0f
                }
            BudgetUiModel(
                id = budget.id,
                period = text,
                name = budget.name,
                percent = progress,
                percentText = (progress * 100).format(2) + "%",
                limit = budget.limit,
                limitText = budget.limit.formatWith(platform, currency, preserveDecimals),
                balance = budget.balance!!,
                balanceText = budget.balance.formatWith(platform, currency, preserveDecimals),
                isUpcoming = budget.type == BudgetType.OneTime && today < helper.dateStart,
                isCompleted = budget.type == BudgetType.OneTime && today >= helper.dateEnd,
                periodEnd = helper.dateEnd,
                periodStart = helper.dateStart
            )
        }
    }
        .filter { list -> list.all { it.id.isNotEmpty() } }
        .combine(preferenceAccessor.budgetsOrderFlow) { list, order ->
            if (order.isEmpty())
                return@combine list

            val mutableList = list.toMutableList()
            val mutableOrder = order.toMutableList()
            var i = 0
            while (i < mutableOrder.size) {
                val model = mutableList.firstOrNull { it.id == mutableOrder[i] }
                if (model != null) {
                    mutableList.remove(model)
                    mutableList.add(i, model)
                    ++i
                } else {
                    mutableOrder.removeAt(i)
                }
            }
            if (mutableOrder.toSet() != order.toSet())
                preferenceAccessor.setBudgetsOrder(mutableOrder)
            mutableList
        }

    val budgets = _budgetsFlow
        .map { list -> list.filter { !it.isCompleted }.toImmutableList() }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    val completedBudgets = _budgetsFlow
        .map { list ->
            list.filter { it.isCompleted }
                .sortedByDescending { it.periodEnd }
                .toImmutableList()
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    /** Formats amounts in the main currency */
    val amountFormat: StateFlow<(BigDecimal) -> String> = combine(
        database.currencyRepo.mainCurrency,
        transactionPreferences.preserveDecimalsFlow
    ) { currency, preserveDecimals ->
        { value: BigDecimal -> value.formatWith(platform, currency, preserveDecimals) }
    }.stateIn(viewModelScope, SharingStarted.Lazily) { it.toPlainString() }

    fun delete(budgetId: Uuid, onDelete: () -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        database.runInTransaction {
            val budget = database.budgetDao.getLive(budgetId).first() ?: return@runInTransaction
            database.budgetDao.saveBudgetDeleted(budget)
            database.budgetDao.remove(budget)
            GlobalBus.post(DataChangeNotification("Budget", budget))
        }
        onDelete()
    }

    // Re-reads budgets so balances of a period that rolled over while the app was in background get recalculated
    fun refresh() = _tableNotification.update { x -> x + 1 }

    fun applyOrder(order: List<Uuid>) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setBudgetsOrder(order)
    }

    private suspend fun updateBalance(budget: Budget): Boolean {
        val balance =
            BudgetBalanceHelper.getBudgetBalance(budget, database, currentLocalDateTime())
        if (balance != budget.balance) {
            budget.balance = balance
            budget.lastUpdate = currentLocalDateTime()
            database.budgetDao.update(budget)
            return true
        }
        return false
    }

    init {
        viewModelScope.launch {
            EventsReceiver().subscribe<SqlTableNotification> {
                if (it.tableName == "Budget") {
                    _tableNotification.update { x -> x + 1 }
                }
            }
        }
    }
}
