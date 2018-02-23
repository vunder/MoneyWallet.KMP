package ru.alexeystarchikov.moneywallet.Dagger.Components;

import javax.inject.Singleton;

import dagger.Component;
import ru.alexeystarchikov.moneywallet.AccountDetailsFragment;
import ru.alexeystarchikov.moneywallet.Dagger.Modules.AppModule;
import ru.alexeystarchikov.moneywallet.Dagger.Modules.DatabaseModule;
import ru.alexeystarchikov.moneywallet.Dagger.Modules.InternalInfrastructureModule;
import ru.alexeystarchikov.moneywallet.ReviewFragment;
import ru.alexeystarchikov.moneywallet.TransactionFragment;

@Component(modules = { AppModule.class, DatabaseModule.class, InternalInfrastructureModule.class })
@Singleton
public interface AppComponent {
    void inject(TransactionFragment fragment);
    void inject(ReviewFragment fragment);
    void inject(AccountDetailsFragment fragment);
}
