package ru.alexeystarchikov.moneywallet.Dagger.Modules;

import android.app.Application;
import androidx.annotation.NonNull;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.eventbus.DefaultEventBus;
import ru.alexeystarchikov.moneywallet.eventbus.EventBus;

@Module
public class InternalInfrastructureModule {

    @Provides
    @NonNull
    @Singleton
    public OneDriveClientWrapper provideOneDriveClientWrapper(Application application) {
        return new OneDriveClientWrapper((App) application);
    }

    @Provides
    @NonNull
    @Singleton
    public EventBus provideEventBus() {
        return new DefaultEventBus();
    }

}
