package ru.alexeystarchikov.moneywallet.dagger.modules

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.alexeystarchikov.moneywallet.synchronization.data.service.*
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.*
import javax.inject.Named
import javax.inject.Singleton

@InstallIn(SingletonComponent::class)
@Module
class SynchronizationModule {
    @Provides
    @Singleton
    fun providePurchaseService(): PurchaseService = PurchaseServiceImpl()

    @Provides
    @Singleton
    @Named("Sync")
    fun provideSyncAuthWrapper(): MSALWrapper =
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
        @Named("Sync")
        msalWrapper: MSALWrapper,
        purchaseService: PurchaseService
    ): LicenseService =
        LicenseServiceImpl(msalWrapper, purchaseService)

    @Provides
    @Singleton
    fun provideSyncService(): SyncService =
        SyncServiceImpl()
}
