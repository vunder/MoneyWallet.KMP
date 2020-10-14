package ru.alexeystarchikov.moneywallet.Dagger.Modules;

import android.app.Application;

import java.util.Set;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.multibindings.IntoSet;
import ru.alexeystarchikov.moneywallet.data.repository.MobileServicesRepositoryImpl;
import ru.alexeystarchikov.moneywallet.data.source.availability.EmuiDataSource;
import ru.alexeystarchikov.moneywallet.data.source.availability.GoogleServicesAvailabilityDataSource;
import ru.alexeystarchikov.moneywallet.data.source.availability.HuaweiServicesAvailabilityDataSource;
import ru.alexeystarchikov.moneywallet.data.source.availability.MobileServicesAvailabilityDataSource;
import ru.alexeystarchikov.moneywallet.domain.repository.MobileServicesRepository;
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType;
import ru.alexeystarchikov.moneywallet.domain.repository.LocationRepository;
import ru.alexeystarchikov.moneywallet.data.repository.LocationRepositoryImpl;

@Module
public class MobileServicesModule {
    @Provides
    @Singleton
    EmuiDataSource provideEmuiDataSource() {
        return new EmuiDataSource();
    }

    @Provides
    @IntoSet
    MobileServicesAvailabilityDataSource provideGoogleServicesAvailabilityDataSource(Application application) {
        return new GoogleServicesAvailabilityDataSource(application);
    }

    @Provides
    @IntoSet
    MobileServicesAvailabilityDataSource provideHuaweiServicesAvailabilityDataSource(Application application, EmuiDataSource emuiDataSource) {
        return new HuaweiServicesAvailabilityDataSource(application, emuiDataSource);
    }

    @Provides
    @Singleton
    MobileServicesRepository provideMobileServicesRepository(Set<MobileServicesAvailabilityDataSource> mobileServices) {
        return new MobileServicesRepositoryImpl(mobileServices);
    }

    @Provides
    @Singleton
    SelectMobileServiceType provideSelectMobileServiceType(MobileServicesRepository mobileServicesRepository) {
        return new SelectMobileServiceType(mobileServicesRepository);
    }

    @Provides
    @Singleton
    LocationRepository provideLocationRepository(SelectMobileServiceType selectMobileServiceType) {
        return new LocationRepositoryImpl(selectMobileServiceType);
    }
}
