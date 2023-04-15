package ru.alexeystarchikov.moneywallet.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.*
import javax.inject.Inject

@HiltViewModel
class BudgetsViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase
) : ViewModel() {
    val mainCurrency = mDatabase.currencyRepo.mainCurrency(viewModelScope)
    val budgets = mDatabase.budgetDao.allObservable

    fun hasNoAccounts() = !mDatabase.accountDao.hasItems()

    fun updateBalance(budget: Budget) {
        val balance =
            BudgetBalanceHelper.getBudgetBalance(budget, mDatabase)
        budget.balance = balance
        budget.lastUpdate =
            Calendar.getInstance(Locale.getDefault()).time
        mDatabase.budgetDao.update(budget)
    }

    fun delete(budget: Budget) {
        mDatabase.budgetDao.remove(budget)
        GlobalBus.post(DataChangeNotification("Budget", budget))
    }
}
