package ru.alexeystarchikov.moneywallet.dagger.modules

import android.app.Application
import dagger.Module
import dagger.Provides
import ru.alexeystarchikov.moneywallet.AppStoreCheck
import ru.alexeystarchikov.moneywallet.StoreCheck
import ru.alexeystarchikov.moneywallet.cloud.OneDriveAuthenticator
import ru.alexeystarchikov.moneywallet.cloud.OneDriveAuthenticatorImpl
import ru.alexeystarchikov.moneywallet.cloud.CloudServiceWrapper
import ru.alexeystarchikov.moneywallet.cloud.CloudService
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.data.repository.CurrencyInfoRepositoryImpl
import ru.alexeystarchikov.moneywallet.data.repository.DataPreferencesWorkerStorageRepository
import ru.alexeystarchikov.moneywallet.domain.WorkerStorageRepository
import ru.alexeystarchikov.moneywallet.eventbus.DefaultEventBus
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfoRepository
import javax.inject.Singleton

@Module
class InternalInfrastructureModule {
    @Provides
    @Singleton
    fun provideOneDriveService(application: Application): CloudService {
        return CloudServiceWrapper(application as App)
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

    @Provides
    @Singleton
    fun provideAppStoreCheck(): AppStoreCheck = StoreCheck()

    @Provides
    @Singleton
    fun provideWorkerStorageRepository(): WorkerStorageRepository =
        DataPreferencesWorkerStorageRepository()
}
