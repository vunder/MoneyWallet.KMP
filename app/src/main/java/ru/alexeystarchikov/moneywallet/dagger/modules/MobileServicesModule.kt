package ru.alexeystarchikov.moneywallet.dagger.modules

import android.app.Application
import dagger.Module
import dagger.Provides
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.data.repository.MobileServicesRepositoryImpl
import ru.alexeystarchikov.moneywallet.data.source.availability.EmuiDataSource
import ru.alexeystarchikov.moneywallet.data.source.availability.GoogleServicesAvailabilityDataSource
import ru.alexeystarchikov.moneywallet.data.source.availability.HuaweiServicesAvailabilityDataSource
import ru.alexeystarchikov.moneywallet.data.source.availability.MobileServicesAvailabilityDataSource
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserverImpl
import ru.alexeystarchikov.moneywallet.domain.AppUpdateCheck
import ru.alexeystarchikov.moneywallet.domain.ApplicationUpdateChecker
import ru.alexeystarchikov.moneywallet.domain.repository.MobileServicesRepository
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import javax.inject.Singleton

@Module
class MobileServicesModule {
    @Provides
    @Singleton
    fun provideMobileServicesRepository(application: Application): MobileServicesRepository {
        val mobileServices: Set<MobileServicesAvailabilityDataSource> = setOf(
            HuaweiServicesAvailabilityDataSource(application, EmuiDataSource()),
            GoogleServicesAvailabilityDataSource(application)
        )
        return MobileServicesRepositoryImpl(mobileServices)
    }

    @Provides
    @Singleton
    fun provideSelectMobileServiceType(mobileServicesRepository: MobileServicesRepository): SelectMobileServiceType {
        return SelectMobileServiceType(mobileServicesRepository)
    }

    @Provides
    @Singleton
    fun provideLocationObserver(application: Application): LocationObserver {
        return LocationObserverImpl((application as App).activity!!, true)
    }

    @Provides
    @Singleton
    fun provideAppUpdateCheck(): AppUpdateCheck =
        ApplicationUpdateChecker()
}
