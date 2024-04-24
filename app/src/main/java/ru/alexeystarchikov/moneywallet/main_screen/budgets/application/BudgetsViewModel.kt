package ru.alexeystarchikov.moneywallet.main_screen.budgets.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import java.math.BigDecimal
import java.math.MathContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class BudgetsViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: PreferenceAccessor
) : ViewModel() {
    private val _notificationsFlow = MutableSharedFlow<Int>(0)
    private val _triggerFlow = merge(flowOf(1), _notificationsFlow)
    private val _order = mutableListOf<UUID>()
    private val _orderChangedFlow = MutableStateFlow(0)

    private val _budgetsFlow = combine(
        database.budgetDao.allObservable,
        database.currencyRepo.mainCurrency
    ) { budgets, currency ->
        val today = Calendar.getInstance(Locale.getDefault()).apply { resetTime() }.time
        budgets.map { budget ->
            val helper = BudgetTypeHelper(budget.type, budget.startDate, budget.endDate)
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
                BudgetType.Weekly -> {
                    SimpleDateFormat("E", Locale.getDefault())
                }

                BudgetType.Monthly -> {
                    SimpleDateFormat("dd.MM", Locale.getDefault())
                }

                BudgetType.Yearly -> {
                    SimpleDateFormat("LLLL", Locale.getDefault())
                }
            }
            val text =
                "${dateFormat.format(helper.dateStart)} - ${dateFormat.format(helper.budgetDateEnd)}"
            val progress =
                if (budget.balance != null && budget.limit.compareTo(BigDecimal.ZERO) != 0) {
                    budget.balance!!
                        .divide(budget.limit, MathContext.DECIMAL128)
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
                percentText = String.format(Locale.getDefault(), "%.2f%%", progress * 100),
                limit = budget.limit,
                limitText = currency.amountToText(budget.limit),
                balance = budget.balance!!,
                balanceText = currency.amountToText(budget.balance)
            )
        }
    }
        .filter { list -> list.all { it.id.isNotEmpty() } }
        .combine(_orderChangedFlow) { list, _ ->
            val order = preferenceAccessor.budgetsOrder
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
                preferenceAccessor.budgetsOrder = mutableOrder
            mutableList
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    val budgets = _triggerFlow
        .flatMapLatest { _budgetsFlow }
        .map { it.toImmutableList() }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    fun delete(budgetId: UUID) {
        val budget = database.budgetDao[budgetId]!!
        database.budgetDao.remove(budget)
        GlobalBus.post(DataChangeNotification("Budget", budget))
    }

    fun updateOrder(order: List<UUID>) {
        _order.clear()
        _order.addAll(order)
    }

    fun applyOrder() {
        if (_order.isEmpty())
            return

        preferenceAccessor.budgetsOrder = _order
        _order.clear()
        _orderChangedFlow.update { it + 1 }
    }

    private fun updateBalance(budget: Budget): Boolean {
        val balance =
            BudgetBalanceHelper.getBudgetBalance(budget, database)
        if (balance != budget.balance) {
            budget.balance = balance
            budget.lastUpdate =
                Calendar.getInstance(Locale.getDefault()).time
            database.budgetDao.update(budget)
            return true
        }
        return false
    }

    init {
        EventsReceiver()
//            .bindLifecycle(this)
            .subscribe<SyncNotification> {
                if (it.tableName == "Budget")
                    _notificationsFlow.emit(1)
            }
    }
}
