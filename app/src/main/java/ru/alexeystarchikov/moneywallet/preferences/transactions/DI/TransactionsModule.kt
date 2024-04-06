package ru.alexeystarchikov.moneywallet.preferences.transactions.DI

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.preferences.transactions.application.TransactionsUseCasesImpl
import ru.alexeystarchikov.moneywallet.preferences.transactions.domain.TransactionsUseCasesFactory

@Module
@InstallIn(ViewModelComponent::class)
class TransactionsModule {
    @Provides
    @ViewModelScoped
    fun provideTransactionsUseCasesFactory(database: MoneyWalletDatabase): TransactionsUseCasesFactory =
        TransactionsUseCasesImpl(database)
}
