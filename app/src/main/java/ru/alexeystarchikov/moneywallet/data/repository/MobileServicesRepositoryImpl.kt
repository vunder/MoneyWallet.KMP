package ru.alexeystarchikov.moneywallet.data.repository

import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.core.Single
import ru.alexeystarchikov.moneywallet.data.source.availability.MobileServicesAvailabilityDataSource
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceEnvironment
import ru.alexeystarchikov.moneywallet.domain.repository.MobileServicesRepository

class MobileServicesRepositoryImpl(
        private val mobileServices: Set<MobileServicesAvailabilityDataSource>
) : MobileServicesRepository {

    override fun getAvailableServices(): Single<Set<MobileServiceEnvironment>> = Observable
            .fromIterable(mobileServices)
            .flatMapMaybe { it.getState() }
            .toList()
            .map { it.toSet() }
}
