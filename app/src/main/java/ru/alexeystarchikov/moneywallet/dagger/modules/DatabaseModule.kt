package ru.alexeystarchikov.moneywallet.dagger.modules

import android.app.Application
import dagger.Module
import dagger.Provides
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase.Companion.createInstance
import javax.inject.Singleton

@Module
class DatabaseModule {
    @Provides
    @Singleton
    fun provideMoneyWalletDatabase(application: Application): MoneyWalletDatabase {
        return createInstance(application)
    }
}
