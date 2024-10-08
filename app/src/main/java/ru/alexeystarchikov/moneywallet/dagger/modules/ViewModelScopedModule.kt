package ru.alexeystarchikov.moneywallet.dagger.modules

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ViewModelScoped
import ru.alexeystarchikov.moneywallet.accounts.domain.CalculateInterestUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.GetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.application.CategoryUiModelFactoryImpl
import ru.alexeystarchikov.moneywallet.application.ScheduleOverdueCalculatorImpl
import ru.alexeystarchikov.moneywallet.application.SystemContactsProviderImpl
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdueCalculator
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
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
    fun provideAccountDetailsUseCaseFactory(
        database: MoneyWalletDatabase,
        timeService: TimeService,
        getAccountInterestInfoUseCase: GetAccountInterestInfoUseCase,
        calculateInterestUseCase: CalculateInterestUseCase
    ): AccountDetailsUseCaseFactory =
        AccountDetailsUseCaseFactoryImpl(
            database,
            timeService,
            getAccountInterestInfoUseCase,
            calculateInterestUseCase
        )

    @Provides
    @ViewModelScoped
    fun provideAccountUiModelFactory(
        database: MoneyWalletDatabase,
        accountDetailsUseCaseFactory: AccountDetailsUseCaseFactory
    ): AccountUiModelFactory =
        AccountUiModelFactoryImpl(database, accountDetailsUseCaseFactory)

    @Provides
    @ViewModelScoped
    fun provideCategoryUiModelFactory(): CategoryUiModelFactory =
        CategoryUiModelFactoryImpl()

    @Provides
    @ViewModelScoped
    fun provideSystemContactsProvider(@ApplicationContext context: Context): SystemContactsProvider =
        SystemContactsProviderImpl(context)

    @Provides
    @ViewModelScoped
    fun provideScheduleOverdueCalculator(): ScheduleOverdueCalculator =
        ScheduleOverdueCalculatorImpl()
}
