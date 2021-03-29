package ru.alexeystarchikov.moneywallet.dagger.modules

import dagger.Module
import dagger.Provides
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import ru.alexeystarchikov.moneywallet.synchronization.data.service.DotmimServiceImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.LicenseServiceImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.MSALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.PurchaseServiceImpl
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.DotmimService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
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
    fun provideDotmimService(): DotmimService =
            DotmimServiceImpl()
}
