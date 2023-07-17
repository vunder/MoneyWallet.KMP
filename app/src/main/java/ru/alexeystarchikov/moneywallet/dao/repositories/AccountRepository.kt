package ru.alexeystarchikov.moneywallet.dao.repositories

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import ru.alexeystarchikov.moneywallet.dao.AccountDao

class AccountRepository(private val dao: AccountDao) {
    val all
        get() = dao.all
            .onEach { Log.d("dao", "AccountRepository.all before sharing") }
            // disabled
            .shareIn(CoroutineScope(Dispatchers.Default), SharingStarted.Lazily, 1)
            .onEach { Log.d("dao", "AccountRepository.all after sharing") }

    val allWithCurrency
        get() = dao.allWithCurrency()
            .onEach { Log.d("dao", "AccountRepository.allWithCurrency before sharing") }
            // disabled
            .shareIn(CoroutineScope(Dispatchers.Default), SharingStarted.Lazily, 1)
            .onEach { Log.d("dao", "AccountRepository.allWithCurrency after sharing") }

    val groupsWithDetails
        get() = dao.groupsWithDetails()
            .onEach { Log.d("dao", "AccountRepository.groupsWithDetails before sharing") }
            .shareIn(CoroutineScope(Dispatchers.Default), SharingStarted.Lazily, 1)
            .onEach { Log.d("dao", "AccountRepository.groupsWithDetails after sharing") }

    init {
        Log.d("dao", "AccountRepository ctor")
    }
}
