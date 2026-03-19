package ru.alexeystarchikov.moneywallet.dao.repositories

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.models.Currency

interface CurrencyRepository {
    val observeAll: Flow<List<Currency>>
    val mainCurrency: SharedFlow<Currency>
}

class CurrencyRepositoryImpl(private val mDao: CurrencyDao) : CurrencyRepository {
    override val observeAll by lazy {
        mDao.observeAll()
            .onEach { Log.d("dao", "CurrencyRepository.observeAll before sharing") }
            // disabled
            .shareIn(CoroutineScope(Dispatchers.Default), SharingStarted.Lazily, 1)
            .onEach { Log.d("dao", "CurrencyRepository.observeAll after sharing") }
    }

    override val mainCurrency by lazy {
        observeAll
            .map { it.firstOrNull { i -> i.isMain } ?: Currency.UNKNOWN }
            .shareIn(CoroutineScope(Dispatchers.Default), SharingStarted.Lazily, 1)
    }

    init {
        Log.d("dao", "CurrencyRepository ctor")
    }
}
