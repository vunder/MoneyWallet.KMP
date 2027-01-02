package ru.alexeystarchikov.moneywallet.dao.repositories

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.models.Account
import kotlin.uuid.Uuid

class AccountRepository(
    private val dao: AccountDao,
    private val sharingDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    val all by lazy {
        dao.all
            .onEach { Log.d("dao", "AccountRepository.all before sharing") }
            // disabled
            .shareIn(CoroutineScope(sharingDispatcher), SharingStarted.Lazily, 1)
            .onEach { Log.d("dao", "AccountRepository.all after sharing") }
    }

    val allWithBalance by lazy {
        all
            .onEach { items ->
                items.filter { it.balance == null }
                    .forEach { updateAccountBalance(it) }
            }
            .filter { it.all { item -> item.balance != null } }
    }

    val allWithBalanceNoCache by lazy {
        dao.all
            .onEach { items ->
                items.filter { it.balance == null }
                    .forEach { updateAccountBalance(it) }
            }
            .filter { it.all { item -> item.balance != null } }
    }

    val groupsWithDetails by lazy {
        dao.groupsWithDetails()
            .onEach { Log.d("dao", "AccountRepository.groupsWithDetails before sharing") }
            .onEach { items ->
                items
                    .flatMap { it.accounts }
                    .filter { it.balance == null }
                    .forEach {
                        updateAccountBalance(it)
                    }
            }
            .filter { it.all { item -> item.accounts.all { a -> a.balance != null } } }
            .onEach { groups ->
                groups.forEach { group ->
                    val pairs = group.pairs.associateBy { it.accountId }
                    group.accounts = group.accounts.sortedBy { a -> pairs[a.id]?.order ?: 0 }
                }
            }
            .shareIn(CoroutineScope(sharingDispatcher), SharingStarted.Lazily, 1)
            .onEach { Log.d("dao", "AccountRepository.groupsWithDetails after sharing") }
    }

    private suspend fun updateAccountBalance(account: Account) {
        val balance = dao.getBalance(account.id)
        if (account.balance == null || account.balance!!.subtract(balance).abs()
                .toDouble() > 1e-6
        ) {
            Log.d(
                "dao",
                "updateAccountBalance: [${account.name}] Updating balance from ${account.balance} to $balance"
            )
            account.balance = balance
            dao.update(account)
            account.balance = null
        }
    }

    suspend fun getWithBalance(id: Uuid): Account? {
        val account = dao.get(id) ?: return null
        if (account.balance == null) {
            val balance = dao.getBalance(account.id)
            Log.d(
                "dao",
                "getWithCurrency: [${account.name}] Updating balance from ${account.balance} to $balance"
            )
            account.balance = balance
            dao.update(account)
        }
        return account
    }

    init {
        Log.d("dao", "AccountRepository ctor")
    }
}
