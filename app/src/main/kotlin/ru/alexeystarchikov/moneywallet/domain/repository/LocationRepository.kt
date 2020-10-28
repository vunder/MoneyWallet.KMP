package ru.alexeystarchikov.moneywallet.domain.repository

import android.app.Activity
import io.reactivex.rxjava3.core.Single
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver

interface LocationRepository {
    fun getAvailableObserver(activity: Activity, checkLastKnowLocation: Boolean = true): Single<LocationObserver?>
}
