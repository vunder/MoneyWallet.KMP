package ru.alexeystarchikov.moneywallet.dagger.modules

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ViewModelScoped
import ru.alexeystarchikov.moneywallet.application.SharedDataPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.SharedDataPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountDetailsUseCaseFactoryImpl
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountUiModelFactoryImpl
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountDetailsUseCaseFactory
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.services.TimeService

@Module
@InstallIn(ViewModelComponent::class)
class ViewModelScopedModule {
    @Provides
    @ViewModelScoped
    fun provideSharedDataPreferenceAccessor(@ApplicationContext context: Context): SharedDataPreferenceAccessor =
        SharedDataPreferenceAccessorImpl(context)

    @Provides
    @ViewModelScoped
    fun provideAccountDetailsUseCaseFactory(
        database: MoneyWalletDatabase,
        timeService: TimeService
    ): AccountDetailsUseCaseFactory =
        AccountDetailsUseCaseFactoryImpl(database, timeService)

    @Provides
    @ViewModelScoped
    fun provideAccountUiModelFactoryImpl(
        database: MoneyWalletDatabase,
        accountDetailsUseCaseFactory: AccountDetailsUseCaseFactory,
        preferenceAccessor: TransactionPreferenceAccessor
    ): AccountUiModelFactory =
        AccountUiModelFactoryImpl(database, preferenceAccessor, accountDetailsUseCaseFactory)
}
