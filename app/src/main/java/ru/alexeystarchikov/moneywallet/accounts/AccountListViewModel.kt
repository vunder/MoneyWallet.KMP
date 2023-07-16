package ru.alexeystarchikov.moneywallet.accounts

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.onEach
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase

class AccountListViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val database: MoneyWalletDatabase
) : ViewModel() {
    val accounts = database.accountRepo.allWithCurrency
        .onEach { items ->
            items.filter { it.account.balance == null }.forEach {
                val balance = database.accountDao.getBalance(it.account.id)
                if (it.account.balance == null || it.account.balance!!.subtract(balance).abs()
                        .toDouble() > 1e-6
                ) {
                    Log.d(
                        "accounts list",
                        "viewmodel: [${it.account.name}] Updating balance from ${it.account.balance} to $balance"
                    )
                    it.account.balance = balance
                    database.accountDao.update(it.account)
                    it.account.balance = null
                }
            }
        }
        .filter { it.all { item -> item.account.balance != null } }

    val groupDetails = database.accountRepo.groupsWithDetails
        .onEach { items ->
            items
                .flatMap { it.accounts }
                .filter { it.balance == null }
                .distinctBy { it.id }
                .forEach {
                    val balance = database.accountDao.getBalance(it.id)
                    if (it.balance == null || it.balance!!.subtract(balance).abs()
                            .toDouble() > 1e-6
                    ) {
                        Log.d(
                            "accounts list",
                            "viewmodel: [${it.name}] Updating balance from ${it.balance} to $balance in group"
                        )
                        it.balance = balance
                        database.accountDao.update(it)
                        it.balance = null
                    }
                }
        }
        .filter { it.all { item -> item.accounts.all { a -> a.balance != null } } }
}