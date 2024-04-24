package ru.alexeystarchikov.moneywallet.dao.repositories

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.models.Account
import java.util.UUID

class AccountRepository(private val dao: AccountDao) {
    val all by lazy {
        dao.all
            .onEach { Log.d("dao", "AccountRepository.all before sharing") }
            // disabled
            .shareIn(CoroutineScope(Dispatchers.Default), SharingStarted.Lazily, 1)
            .onEach { Log.d("dao", "AccountRepository.all after sharing") }
    }

    val allWithCurrency by lazy {
        dao.allWithCurrency()
            .onEach { Log.d("dao", "AccountRepository.allWithCurrency before sharing") }
            // disabled
            .shareIn(CoroutineScope(Dispatchers.Default), SharingStarted.Lazily, 1)
            .onEach { Log.d("dao", "AccountRepository.allWithCurrency after sharing") }
    }

    val allWithCurrencyAndBalance by lazy {
        allWithCurrency
            .onEach { items ->
                items.filter { it.account.balance == null }
                    .forEach { updateAccountBalance(it.account) }
            }
            .filter { it.all { item -> item.account.balance != null } }
    }

    val groupsWithDetails by lazy {
        dao.groupsWithDetails()
            .onEach { Log.d("dao", "AccountRepository.groupsWithDetails before sharing") }
            .onEach { items ->
                items
                    .flatMap { it.accounts }
                    .filter { it.balance == null }
                    .forEach(::updateAccountBalance)
            }
            .filter { it.all { item -> item.accounts.all { a -> a.balance != null } } }
            .onEach { groups ->
                groups.forEach { group ->
                    val pairs = group.pairs.associateBy { it.accountId }
                    group.accounts = group.accounts.sortedBy { a -> pairs[a.id]?.order ?: 0 }
                }
            }
            .shareIn(CoroutineScope(Dispatchers.Default), SharingStarted.Lazily, 1)
            .onEach { Log.d("dao", "AccountRepository.groupsWithDetails after sharing") }
    }

    private fun updateAccountBalance(account: Account) {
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

    fun getWithCurrency(id: UUID): AccountWithCurrency? {
        val data = dao.getWithCurrency(id) ?: return null
        val account = data.account
        if (account.balance == null) {
            val balance = dao.getBalance(account.id)
            Log.d(
                "dao",
                "getWithCurrency: [${account.name}] Updating balance from ${account.balance} to $balance"
            )
            account.balance = balance
            dao.update(account)
        }
        return data
    }

    init {
        Log.d("dao", "AccountRepository ctor")
    }
}
