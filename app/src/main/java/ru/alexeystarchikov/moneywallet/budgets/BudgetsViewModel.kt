package ru.alexeystarchikov.moneywallet.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.math.BigDecimal
import java.math.MathContext
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

@HiltViewModel
class BudgetsViewModel @Inject constructor(
    private val database: MoneyWalletDatabase
) : ViewModel() {
    private val _notificationsFlow = MutableSharedFlow<String>(1)
    private val _triggerFlow = merge(flowOf("Budget"), _notificationsFlow)

    val mainCurrency = database.currencyRepo.mainCurrency
        .stateIn(viewModelScope, SharingStarted.Lazily, Currency.UNKNOWN)

    val budgets = database.budgetDao.allObservable
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val data
        get() = combine(
            database.budgetDao.allObservable,
            database.currencyRepo.mainCurrency,
            _triggerFlow
        ) { budgets, currency, _ ->
            budgets.map { budget ->
                val helper = BudgetTypeHelper(budget.type, budget.startDate, budget.endDate)
                if (budget.lastUpdate != null && budget.lastUpdate!! < helper.dateStart) {
                    updateBalance(budget)
                    return@map BudgetUiModel(
                        id = emptyGuid(),
                        "",
                        "",
                        0f,
                        "",
                        "",
                        ""
                    )
                }

                val dateFormat = when (budget.type) {
                    BudgetType.Weekly -> {
                        SimpleDateFormat("E", Locale.getDefault())
                    }

                    BudgetType.Monthly -> {
                        SimpleDateFormat("dd.MM", Locale.getDefault())
                    }

                    BudgetType.Yearly -> {
                        SimpleDateFormat("MMM", Locale.getDefault())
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
                    percentText = String.format(Locale.getDefault(), "%.2f%%", progress),
                    limitText = currency.amountToText(budget.limit),
                    balanceText = currency.amountToText(budget.balance)
                )
            }
        }
            .filter { list -> list.all { it.id.isNotEmpty() } }
            .map { it.toPersistentList() }
            .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    fun delete(budgetId: UUID) {
        val budget = database.budgetDao[budgetId]!!
        database.budgetDao.remove(budget)
        GlobalBus.post(DataChangeNotification("Budget", budget))
    }

    fun triggerUpdate(value: String) = viewModelScope.launch {
        _notificationsFlow.emit(value)
    }

    private fun updateBalance(budget: Budget) {
        val balance =
            BudgetBalanceHelper.getBudgetBalance(budget, database)
        budget.balance = balance
        budget.lastUpdate =
            Calendar.getInstance(Locale.getDefault()).time
        database.budgetDao.update(budget)
    }
}
