package ru.alexeystarchikov.moneywallet.dagger.modules

import android.app.Application
import dagger.Module
import dagger.Provides
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserverFused
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserverImpl
import ru.alexeystarchikov.moneywallet.domain.AppUpdateCheck
import ru.alexeystarchikov.moneywallet.domain.ApplicationUpdateChecker
import javax.inject.Singleton

@Module
class MobileServicesModule {
    @Provides
    @Singleton
    fun provideLocationObserver(application: Application): LocationObserver =
//        LocationObserverImpl(
        LocationObserverFused(
            (application as App).activity!!,
            true,
            (application as App).activity!!.lifecycle
        )

    @Provides
    @Singleton
    fun provideAppUpdateCheck(): AppUpdateCheck =
        ApplicationUpdateChecker()
}
