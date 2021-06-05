package ru.alexeystarchikov.moneywallet.domain.repository

import io.reactivex.rxjava3.core.Single
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceEnvironment

interface MobileServicesRepository {
    fun getAvailableServices(): Single<Set<MobileServiceEnvironment>>
}
