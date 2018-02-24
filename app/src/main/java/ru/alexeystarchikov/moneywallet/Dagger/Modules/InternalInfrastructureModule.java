package ru.alexeystarchikov.moneywallet.Dagger.Modules;

import android.app.Application;
import android.support.annotation.NonNull;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Services.Notifications.NotificationService;

@Module
public class InternalInfrastructureModule {

    @Provides
    @NonNull
    @Singleton
    public NotificationService provideNotificationService(Application application) {
        return new NotificationService(application);
    }

    @Provides
    @NonNull
    @Singleton
    public OneDriveClientWrapper provideOneDriveClientWrapper(Application application) {
        return new OneDriveClientWrapper((App) application);
    }

}
