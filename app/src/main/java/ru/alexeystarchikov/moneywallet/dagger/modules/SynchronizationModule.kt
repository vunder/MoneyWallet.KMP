package ru.alexeystarchikov.moneywallet.dagger.modules

import dagger.Module
import dagger.Provides
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import ru.alexeystarchikov.moneywallet.synchronization.data.service.*
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.*
import javax.inject.Singleton

@Module
class SynchronizationModule {
    @Provides
    @Singleton
    fun providePurchaseService(): PurchaseService =
            PurchaseServiceImpl()

    @Provides
    @Singleton
    fun provideAuthWrapper(): MSALWrapper =
            MSALWrapperImpl()

    @Provides
    @Singleton
    fun provideLicenseService(msalWrapper: MSALWrapper, purchaseService: PurchaseService, selectMobileServiceType: SelectMobileServiceType): LicenseService =
            LicenseServiceImpl(msalWrapper, purchaseService, selectMobileServiceType)

    @Provides
    @Singleton
    fun provideSyncService(): SyncService =
        SyncServiceImpl()
}
