package ru.alexeystarchikov.moneywallet.accounts

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.CurrencyWithRate
import ru.alexeystarchikov.moneywallet.models.Account
import javax.inject.Inject

@HiltViewModel
class AccountListViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val database: MoneyWalletDatabase
) : ViewModel() {
    private val viewModeFlow
        get() = savedStateHandle.getStateFlow(VIEW_GROUPS, false)
    private val showClosedAccountsFlow
        get() = savedStateHandle.getStateFlow(SHOW_CLOSED_ACCOUNTS, true)
    private val accountsFlow
        get() = combine(
            database.accountRepo.allWithCurrency,
            showClosedAccountsFlow
        ) { accounts, showClosed ->
            accounts.filter { showClosed || it.account.isOpen }
        }
    private val groupDetailsFlow
        get() = database.accountRepo.groupsWithDetails
            .onEach { items ->
                items
                    .flatMap { it.accounts }
                    .filter { it.balance == null }
//                .distinctBy { it.id }
                    .forEach(::updateAccountBalance)
            }
            .filter { it.all { item -> item.accounts.all { a -> a.balance != null } } }

    val accounts
        get() = viewModeFlow
            .filter { !it }
            .flatMapLatest { accountsFlow }
            .onEach { items ->
                items.filter { it.account.balance == null }
                    .forEach { updateAccountBalance(it.account) }
            }
            .filter { it.all { item -> item.account.balance != null } }

    val accountGroups
        get() = combine(
            viewModeFlow.filter { it }.flatMapLatest { groupDetailsFlow },
            database.currencyDao.observeAll(),
            database.currencyRateDao.latestRates()
        ) { groups, currencies, rates ->
            val currenciesWithDetails = currencies.map {
                CurrencyWithRate().apply {
                    currency = it
                    rate = rates.firstOrNull { rate -> rate.parentCurrencyId == it.id }
                }
            }

            Pair(groups, currenciesWithDetails)
        }

    val viewGroups
        get() = viewModeFlow
    val showClosedAccounts
        get() = showClosedAccountsFlow

    fun setViewGroups(value: Boolean) = savedStateHandle.set(VIEW_GROUPS, value)
    fun setShowClosedAccounts(value: Boolean) = savedStateHandle.set(SHOW_CLOSED_ACCOUNTS, value)

    private fun updateAccountBalance(account: Account) {
        val balance = database.accountDao.getBalance(account.id)
        if (account.balance == null || account.balance!!.subtract(balance).abs()
                .toDouble() > 1e-6
        ) {
            Log.d(
                "accounts list",
                "viewmodel: [${account.name}] Updating balance from ${account.balance} to $balance"
            )
            account.balance = balance
            database.accountDao.update(account)
            account.balance = null
        }
    }

    companion object {
        private const val VIEW_GROUPS = "view-groups"
        private const val SHOW_CLOSED_ACCOUNTS = "show-closed-accounts"
    }
}
