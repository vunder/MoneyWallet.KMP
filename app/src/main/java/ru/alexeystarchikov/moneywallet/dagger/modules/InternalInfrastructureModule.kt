package ru.alexeystarchikov.moneywallet.dagger.modules

import android.app.Application
import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ru.alexeystarchikov.moneywallet.AppStoreCheck
import ru.alexeystarchikov.moneywallet.StoreCheck
import ru.alexeystarchikov.moneywallet.application.AppTracer
import ru.alexeystarchikov.moneywallet.application.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.application.AppTracerConfiguratorImpl
import ru.alexeystarchikov.moneywallet.application.AppTracerImpl
import ru.alexeystarchikov.moneywallet.application.ApplicationPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.PlatformAppTracerConfigurator
import ru.alexeystarchikov.moneywallet.application.PlatformAppTracerConfiguratorImpl
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.application.ScreenLogger
import ru.alexeystarchikov.moneywallet.application.ScreenLoggerImpl
import ru.alexeystarchikov.moneywallet.application.TransactionPreferenceAccessorImpl
import ru.alexeystarchikov.moneywallet.cloud.CloudService
import ru.alexeystarchikov.moneywallet.cloud.CloudServiceWrapper
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.data.TimeServiceImpl
import ru.alexeystarchikov.moneywallet.data.repository.CurrencyInfoRepositoryImpl
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardTotalsStorageImpl
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfoRepository
import ru.alexeystarchikov.moneywallet.synchronization.data.service.MSALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import javax.inject.Named
import javax.inject.Singleton

@InstallIn(SingletonComponent::class)
@Module
class InternalInfrastructureModule {
    @Provides
    @Singleton
    fun provideOneDriveService(
        application: Application,
        @Named("OneDrive") authenticator: AuthLayerWrapper
    ): CloudService {
        return CloudServiceWrapper(application as App, authenticator)
    }

    @Provides
    @Singleton
    @Named("OneDrive")
    fun provideOneDriveAuthWrapper(): AuthLayerWrapper =
        MSALWrapperImpl("OneDriveMSALWrapper", arrayOf("files.readwrite"))

    @Provides
    @Singleton
    fun provideCurrencyInfoRepository(@ApplicationContext context: Context): CurrencyInfoRepository {
        return CurrencyInfoRepositoryImpl(context)
    }

    @Provides
    @Singleton
    fun provideAppStoreCheck(): AppStoreCheck = StoreCheck()

    @Provides
    @Singleton
    fun provideTimeService(): TimeService = TimeServiceImpl()

    @Provides
    @Singleton
    fun provideScreenLogger(@ApplicationContext context: Context): ScreenLogger =
        ScreenLoggerImpl(context)

    @Provides
    @Singleton
    fun providePreferenceAccessor(
        @ApplicationContext context: Context,
        appTracerConfigurator: AppTracerConfigurator
    ): PreferenceAccessor =
        PreferenceAccessorImpl(context, appTracerConfigurator)

    @Provides
    @Singleton
    fun provideApplicationPreferenceAccessor(
        @ApplicationContext context: Context,
        dashboardStorage: DashboardTotalsStorage
    ): ApplicationPreferenceAccessor =
        ApplicationPreferenceAccessorImpl(context, dashboardStorage)

    @Provides
    @Singleton
    fun provideTransactionPreferenceAccessor(@ApplicationContext context: Context): TransactionPreferenceAccessor =
        TransactionPreferenceAccessorImpl(context)

    @Provides
    @Singleton
    fun provideAppTracer(): AppTracer =
        AppTracerImpl()

    @Provides
    @Singleton
    fun provideAppTracerConfigurator(
        @ApplicationContext context: Context,
        platformConfigurator: PlatformAppTracerConfigurator
    ): AppTracerConfigurator =
        AppTracerConfiguratorImpl(context, platformConfigurator)

    @Provides
    fun providePlatformAppTracerConfigurator(@ApplicationContext context: Context): PlatformAppTracerConfigurator =
        PlatformAppTracerConfiguratorImpl(context)

    @Provides
    @Singleton
    fun provideDashboardTotalsStorage(@ApplicationContext context: Context): DashboardTotalsStorage =
        DashboardTotalsStorageImpl(context)
}
