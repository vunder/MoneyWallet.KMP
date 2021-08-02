package ru.alexeystarchikov.moneywallet.dagger.modules

import android.app.Application
import dagger.Module
import dagger.Provides
import ru.alexeystarchikov.moneywallet.cloud.OneDriveAuthenticator
import ru.alexeystarchikov.moneywallet.cloud.OneDriveAuthenticatorImpl
import ru.alexeystarchikov.moneywallet.cloud.OneDriveClientWrapper
import ru.alexeystarchikov.moneywallet.cloud.OneDriveService
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.data.repository.CurrencyInfoRepositoryImpl
import ru.alexeystarchikov.moneywallet.eventbus.DefaultEventBus
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfoRepository
import javax.inject.Singleton

@Module
class InternalInfrastructureModule {
    @Provides
    @Singleton
    fun provideOneDriveService(application: Application): OneDriveService {
        return OneDriveClientWrapper(application as App)
    }

    @Provides
    @Singleton
    fun provideOneDriveAuthenticator(): OneDriveAuthenticator =
        OneDriveAuthenticatorImpl()

    @Provides
    @Singleton
    fun provideEventBus(): EventBus {
        return DefaultEventBus()
    }

    @Provides
    @Singleton
    fun provideCurrencyInfoRepository(application: Application): CurrencyInfoRepository {
        return CurrencyInfoRepositoryImpl(application.applicationContext)
    }
}
