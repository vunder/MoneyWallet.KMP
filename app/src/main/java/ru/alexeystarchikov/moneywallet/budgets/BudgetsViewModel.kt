package ru.alexeystarchikov.moneywallet.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.*
import javax.inject.Inject

@HiltViewModel
class BudgetsViewModel @Inject constructor(
    private val database: MoneyWalletDatabase
) : ViewModel() {
    val mainCurrency = database.currencyRepo.mainCurrency
        .stateIn(viewModelScope, SharingStarted.Lazily, Currency.UNKNOWN)

    val budgets = database.budgetDao.allObservable
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun hasNoAccounts() = !database.accountDao.hasItems()

    fun updateBalance(budget: Budget) {
        val balance =
            BudgetBalanceHelper.getBudgetBalance(budget, database)
        budget.balance = balance
        budget.lastUpdate =
            Calendar.getInstance(Locale.getDefault()).time
        database.budgetDao.update(budget)
    }

    fun delete(budget: Budget) {
        database.budgetDao.remove(budget)
        GlobalBus.post(DataChangeNotification("Budget", budget))
    }
}
