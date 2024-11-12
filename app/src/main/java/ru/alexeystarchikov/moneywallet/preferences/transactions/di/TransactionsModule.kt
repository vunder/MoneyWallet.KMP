package ru.alexeystarchikov.moneywallet.preferences.transactions.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.preferences.transactions.application.TransactionsUseCasesImpl
import ru.alexeystarchikov.moneywallet.preferences.transactions.domain.TransactionsUseCasesFactory

val transactionsModule = module {
    singleOf(::TransactionsUseCasesImpl).bind<TransactionsUseCasesFactory>()
}

@Module
@InstallIn(ViewModelComponent::class)
class TransactionsModule {
    @Provides
    @ViewModelScoped
    fun provideTransactionsUseCasesFactory(database: MoneyWalletDatabase): TransactionsUseCasesFactory =
        TransactionsUseCasesImpl(database)
}
