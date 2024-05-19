package ru.alexeystarchikov.moneywallet.dao.repositories

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.shareIn
import ru.alexeystarchikov.moneywallet.dao.BudgetDao

class BudgetRepository(private val dao: BudgetDao) {
    val all by lazy {
        dao.allObservable
            .shareIn(CoroutineScope(Dispatchers.Default), SharingStarted.WhileSubscribed(5000), 1)
    }
}