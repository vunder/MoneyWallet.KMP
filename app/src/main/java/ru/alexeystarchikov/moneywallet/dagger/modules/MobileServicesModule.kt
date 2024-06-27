package ru.alexeystarchikov.moneywallet.dagger.modules

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserverImpl
import ru.alexeystarchikov.moneywallet.domain.AppUpdateCheck
import ru.alexeystarchikov.moneywallet.domain.ApplicationUpdateChecker
import javax.inject.Singleton

@InstallIn(SingletonComponent::class)
@Module
class MobileServicesModule {
    @Provides
    @Singleton
    fun provideLocationObserver(@ApplicationContext context: Context): LocationObserver =
//        LocationObserverLocationManager(
        LocationObserverImpl(context, true)

    @Provides
    @Singleton
    fun provideAppUpdateCheck(): AppUpdateCheck =
        ApplicationUpdateChecker()
}
