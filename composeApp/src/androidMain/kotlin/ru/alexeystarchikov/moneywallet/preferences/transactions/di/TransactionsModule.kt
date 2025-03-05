package ru.alexeystarchikov.moneywallet.preferences.transactions.di

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.preferences.transactions.application.TransactionsUseCasesImpl
import ru.alexeystarchikov.moneywallet.preferences.transactions.domain.TransactionsUseCasesFactory

val transactionsModule = module {
    singleOf(::TransactionsUseCasesImpl).bind<TransactionsUseCasesFactory>()
}