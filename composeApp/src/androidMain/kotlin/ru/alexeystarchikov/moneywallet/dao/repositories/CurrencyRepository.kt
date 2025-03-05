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
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class CurrencyRepository(private val mDao: CurrencyDao) {
//    fun addCurrency(currency: Currency) =
//        mDao.add(currency)

    fun update(currency: Currency) =
        mDao.update(currency)

    fun remove(currency: Currency) =
        mDao.remove(currency)

//    fun removeRates(currencyId: Uuid) =
//        mDao.removeRates(currencyId)

    val observeAll by lazy {
        mDao.observeAll()
            .onEach { Log.d("dao", "CurrencyRepository.observeAll before sharing") }
            // disabled
            .shareIn(CoroutineScope(Dispatchers.Default), SharingStarted.Lazily, 1)
            .onEach { Log.d("dao", "CurrencyRepository.observeAll after sharing") }
    }

    fun get(id: Uuid): Currency? =
        mDao[id]

    fun byId(id: Uuid): Flow<Currency?> =
        mDao.byId(id)

    fun getForAccount(accountId: Uuid): Currency? =
        mDao.getForAccount(accountId)

    fun getForAccountFlow(accountId: Uuid): Flow<Currency> =
        mDao.getForAccountFlow(accountId)

    fun hasItems(): Boolean =
        mDao.hasItems()

    val mainCurrency by lazy {
        observeAll
            .map { it.firstOrNull { i -> i.isMain } ?: Currency.UNKNOWN }
            .shareIn(CoroutineScope(Dispatchers.Default), SharingStarted.Lazily, 1)
    }

//    fun getRates(currencyId: Uuid): List<CurrencyRate> =
//        mDao.getRates(currencyId)

    fun find(pattern: String): Currency? =
        mDao.find(pattern)

    init {
        Log.d("dao", "CurrencyRepository ctor")
    }
}
