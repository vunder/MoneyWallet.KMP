package ru.alexeystarchikov.moneywallet.Dagger;

import android.app.Application;

import ru.alexeystarchikov.moneywallet.Dagger.Components.AppComponent;
import ru.alexeystarchikov.moneywallet.Dagger.Components.DaggerAppComponent;
import ru.alexeystarchikov.moneywallet.Dagger.Modules.AppModule;
import ru.alexeystarchikov.moneywallet.Dagger.Modules.DatabaseModule;
import ru.alexeystarchikov.moneywallet.Dagger.Modules.InternalInfrastructureModule;

public class App extends Application {

    private AppComponent mAppComponent;

    @Override
    public void onCreate() {
        super.onCreate();
        mAppComponent = DaggerAppComponent.builder()
                .appModule(new AppModule(this))
                .databaseModule(new DatabaseModule())
                .internalInfrastructureModule(new InternalInfrastructureModule())
                .build();
    }

    public AppComponent getAppComponent() {
        return mAppComponent;
    }

}
