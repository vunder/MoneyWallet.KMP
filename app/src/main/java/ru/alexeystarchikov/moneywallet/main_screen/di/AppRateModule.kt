package ru.alexeystarchikov.moneywallet.main_screen.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ru.alexeystarchikov.moneywallet.main_screen.application.AppRateImpl
import ru.alexeystarchikov.moneywallet.main_screen.application.AppRateStorageImpl
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRate
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage

@Module
@InstallIn(SingletonComponent::class)
class AppRateModule {
    @Provides
    fun provideAppRateStorage(@ApplicationContext context: Context): AppRateStorage =
        AppRateStorageImpl(context)

    @Provides
    fun provideAppRate(storage: AppRateStorage): AppRate =
        AppRateImpl(storage)
}