package ru.alexeystarchikov.moneywallet.dagger.modules

import android.app.Application
import dagger.Module
import dagger.Provides
import ru.alexeystarchikov.moneywallet.data.repository.LocationRepositoryImpl
import ru.alexeystarchikov.moneywallet.data.repository.MobileServicesRepositoryImpl
import ru.alexeystarchikov.moneywallet.data.source.availability.EmuiDataSource
import ru.alexeystarchikov.moneywallet.data.source.availability.GoogleServicesAvailabilityDataSource
import ru.alexeystarchikov.moneywallet.data.source.availability.HuaweiServicesAvailabilityDataSource
import ru.alexeystarchikov.moneywallet.data.source.availability.MobileServicesAvailabilityDataSource
import ru.alexeystarchikov.moneywallet.domain.repository.LocationRepository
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
        return SelectMobileServiceType(mobileServicesRepository!!)
    }

    @Provides
    @Singleton
    fun provideLocationRepository(selectMobileServiceType: SelectMobileServiceType): LocationRepository {
        return LocationRepositoryImpl(selectMobileServiceType)
    }
}
