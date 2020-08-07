package ru.alexeystarchikov.moneywallet.Dagger.Modules;

import android.app.Application;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

@Module
public class DatabaseModule {

    @Provides
    @Singleton
    MoneyWalletDatabase provideMoneyWalletDatabase(Application application) {
        return MoneyWalletDatabase.Companion.createInstance(application);
    }
}
