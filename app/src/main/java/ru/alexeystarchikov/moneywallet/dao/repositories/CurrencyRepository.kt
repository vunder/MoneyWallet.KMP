package ru.alexeystarchikov.moneywallet.dao.repositories

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.models.Currency
import java.util.UUID

class CurrencyRepository(private val mDao: CurrencyDao) {
//    fun addCurrency(currency: Currency) =
//        mDao.add(currency)

    fun update(currency: Currency) =
        mDao.update(currency)

    fun remove(currency: Currency) =
        mDao.remove(currency)

//    fun removeRates(currencyId: UUID) =
//        mDao.removeRates(currencyId)

    val observeAll by lazy {
        mDao.observeAll()
            .onEach { Log.d("dao", "CurrencyRepository.observeAll before sharing") }
            // disabled
            .shareIn(CoroutineScope(Dispatchers.Default), SharingStarted.Lazily, 1)
            .onEach { Log.d("dao", "CurrencyRepository.observeAll after sharing") }
    }

    fun get(id: UUID): Currency? =
        mDao[id]

    fun byId(id: UUID): Flow<Currency?> =
        mDao.byId(id)

    fun getForAccount(accountId: UUID): Currency? =
        mDao.getForAccount(accountId)

    fun getForAccountFlow(accountId: UUID): Flow<Currency> =
        mDao.getForAccountFlow(accountId)

    fun hasItems(): Boolean =
        mDao.hasItems()

    val mainCurrency by lazy {
        observeAll
            .map { it.firstOrNull { i -> i.isMain } ?: Currency.UNKNOWN }
            .shareIn(CoroutineScope(Dispatchers.Default), SharingStarted.Lazily, 1)
    }

//    fun getRates(currencyId: UUID): List<CurrencyRate> =
//        mDao.getRates(currencyId)

    fun find(pattern: String): Currency? =
        mDao.find(pattern)

    init {
        Log.d("dao", "CurrencyRepository ctor")
    }
}
