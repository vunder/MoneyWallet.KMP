package ru.alexeystarchikov.moneywallet.data.source.availability

import io.reactivex.rxjava3.core.Maybe
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceEnvironment

interface MobileServicesAvailabilityDataSource {
    fun getState(): Maybe<MobileServiceEnvironment>
}
