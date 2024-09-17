package ru.alexeystarchikov.moneywallet.dagger.modules

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.ExperimentalSerializationApi
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.synchronization.data.service.*
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.*
import javax.inject.Named
import javax.inject.Singleton

@InstallIn(SingletonComponent::class)
@Module
class SynchronizationModule {
    @OptIn(ExperimentalSerializationApi::class)
    @Provides
    @Singleton
    fun providePurchaseService(): PurchaseService = PurchaseServiceImpl()

    @Provides
    @Singleton
    @Named("Sync")
    fun provideSyncAuthWrapper(): AuthLayerWrapper =
        MSALWrapperImpl(
            "SyncMSALWrapper",
            arrayOf(
                "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Sync",
                "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Purchases"
            )
        )

    @Provides
    @Singleton
    fun provideLicenseService(
        @Named("GenericSync")
        authWrapper: AuthLayerWrapper,
        purchaseService: PurchaseService,
        preferenceAccessor: PreferenceAccessor
    ): LicenseService =
        LicenseServiceImpl(authWrapper, purchaseService, preferenceAccessor)

    @Provides
    @Singleton
    fun provideSyncService(): SyncService =
        SyncServiceImpl()

    @Provides
    @Singleton
    @Named("YSync")
    fun provideYALWrapper(@ApplicationContext context: Context): AuthLayerWrapper =
        YALWrapperImpl(
            arrayOf(
                "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Sync",
                "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Purchases"
            ),
            jwtResult = true,
            appContext = context
        )

    @Provides
    @Singleton
    @Named("GenericSync")
    fun provideGenericSyncAuthWrapper(
        preferenceAccessor: PreferenceAccessor,
        @Named("Sync")
        msal: AuthLayerWrapper,
        @Named("YSync")
        yal: AuthLayerWrapper
    ): AuthLayerWrapper =
        GenericALWrapperImpl(preferenceAccessor, msal, yal)
}
