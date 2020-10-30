package ru.alexeystarchikov.moneywallet.data.repository

import android.app.Activity
import android.content.Context
import io.reactivex.rxjava3.core.Single
import ru.alexeystarchikov.moneywallet.data.source.location.GoogleLocationObserver
import ru.alexeystarchikov.moneywallet.data.source.location.HuaweiLocationObserver
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceType
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import ru.alexeystarchikov.moneywallet.domain.repository.LocationRepository
import javax.inject.Inject

class LocationRepositoryImpl @Inject internal constructor(
        private val selectMobileServiceType: SelectMobileServiceType
) : LocationRepository {
    override fun getAvailableObserver(activity: Activity, checkLastKnowLocation: Boolean): Single<LocationObserver?> =
            selectMobileServiceType(SelectMobileServiceType.Case.Location)
                    .toSingle()
                    .map {
                        if (it == MobileServiceType.Google)
                            GoogleLocationObserver(activity, checkLastKnowLocation)
                        else
                            HuaweiLocationObserver(activity, checkLastKnowLocation)
                    }
}
