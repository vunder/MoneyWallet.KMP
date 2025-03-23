package ru.alexeystarchikov.moneywallet.di

import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import ru.alexeystarchikov.moneywallet.accounts.di.accountsModule

fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(sharedModule, accountsModule, transactionProcessingModule, platformModule)
    }
}