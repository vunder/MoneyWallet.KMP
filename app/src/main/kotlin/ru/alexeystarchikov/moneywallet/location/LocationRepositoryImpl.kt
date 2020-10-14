package ru.alexeystarchikov.moneywallet.location

import android.content.Context
import io.reactivex.rxjava3.core.Single
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceType
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import javax.inject.Inject

class LocationRepositoryImpl @Inject internal constructor(
        private val selectMobileServiceType: SelectMobileServiceType
) : LocationRepository {
    override fun getAvailableObserver(context: Context, checkLastKnowLocation: Boolean): Single<LocationObserver?> =
            selectMobileServiceType(SelectMobileServiceType.Case.Location)
                    .toSingle()
                    .map {
                        if (it == MobileServiceType.Google)
                            GoogleLocationObserver(context, checkLastKnowLocation)
                        else
                            HuaweiLocationObserver(context, checkLastKnowLocation)
                    }
}
