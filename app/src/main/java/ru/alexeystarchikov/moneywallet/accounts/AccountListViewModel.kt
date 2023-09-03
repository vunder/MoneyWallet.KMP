package ru.alexeystarchikov.moneywallet.accounts

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.CurrencyWithRate
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

@HiltViewModel
class AccountListViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val database: MoneyWalletDatabase
) : ViewModel() {
    private val viewModeFlow = MutableSharedFlow<Boolean>(1)
    private val showClosedAccountsFlow = MutableSharedFlow<Boolean>(1)
    private val accountsOrderFlow = MutableSharedFlow<String>(1)
    private val accountsFlow
        get() = combine(
            database.accountRepo.allWithCurrency.map { it.toMutableList() },
//            database.accountDao.allWithCurrency().map { it.toMutableList() },
            accountsOrderFlow,
            showClosedAccountsFlow
        ) { accounts, orderString, showClosed ->
            Log.d("accounts list", "viewmodel: New list of accounts from repo")
            if (orderString.isNotEmpty()) {
                val order = orderString
                    .split(",".toRegex())
                    .filter { it.isNotBlank() }
                    .map { it.toUUID() }
                for ((index, id) in order.withIndex()) {
                    accounts.find { it.account.id == id }?.let {
                        accounts.remove(it)
                        val newIndex = max(0, min(index, accounts.size - 1))
                        accounts.add(newIndex, it)
                    }
                }
            }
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
            .onEach {
                it
                    .filter { account -> account.hasNoCurrency() }
                    .forEach { account -> account.currency = Currency.UNKNOWN }
            }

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

    fun setViewGroups(value: Boolean) = viewModeFlow.tryEmit(value)
    fun setAccountsOrder(value: String) = accountsOrderFlow.tryEmit(value)
    fun setShowClosedAccounts(value: Boolean) = showClosedAccountsFlow.tryEmit(value)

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
}
