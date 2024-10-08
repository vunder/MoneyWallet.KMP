package ru.alexeystarchikov.moneywallet.accounts.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ru.alexeystarchikov.moneywallet.accounts.application.CalculateInterestUseCaseImpl
import ru.alexeystarchikov.moneywallet.accounts.application.DateFormatUseCaseImpl
import ru.alexeystarchikov.moneywallet.accounts.application.GetAccountInterestInfoUseCaseImpl
import ru.alexeystarchikov.moneywallet.accounts.application.SetAccountInterestInfoUseCaseImpl
import ru.alexeystarchikov.moneywallet.accounts.domain.CalculateInterestUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.DateFormatUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.GetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.SetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase

@Module
@InstallIn(ViewModelComponent::class)
class Module {
    @Provides
    fun provideDateFormatUseCase(@ApplicationContext context: Context): DateFormatUseCase =
        DateFormatUseCaseImpl(context)

    @Provides
    fun provideGetAccountInterestInfoUseCase(database: MoneyWalletDatabase): GetAccountInterestInfoUseCase =
        GetAccountInterestInfoUseCaseImpl(database)

    @Provides
    fun provideSetAccountInterestInfoUseCase(database: MoneyWalletDatabase): SetAccountInterestInfoUseCase =
        SetAccountInterestInfoUseCaseImpl(database)
}

@Module
@InstallIn(SingletonComponent::class)
class SingletonModule {
    @Provides
    fun provideCalculateInterestUseCase(database: MoneyWalletDatabase): CalculateInterestUseCase =
        CalculateInterestUseCaseImpl(database)
}
