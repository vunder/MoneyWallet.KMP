package ru.alexeystarchikov.moneywallet.dagger.modules

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.alexeystarchikov.moneywallet.calendar.useCases.CalendarUseCases
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import javax.inject.Singleton

@InstallIn(SingletonComponent::class)
@Module
class CalendarModule {
    @Provides
    @Singleton
    fun provideUseCases(database: MoneyWalletDatabase) = CalendarUseCases(database)
}
