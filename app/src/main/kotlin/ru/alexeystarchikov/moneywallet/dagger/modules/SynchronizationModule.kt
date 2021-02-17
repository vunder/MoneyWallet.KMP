package ru.alexeystarchikov.moneywallet.dagger.modules

import dagger.Module
import dagger.Provides
import ru.alexeystarchikov.moneywallet.synchronization.data.service.PurchaseServiceImpl
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import javax.inject.Singleton

@Module
class SynchronizationModule {
    @Provides
    @Singleton
    fun providePurchaseService(): PurchaseService {
        return PurchaseServiceImpl()
    }
}
