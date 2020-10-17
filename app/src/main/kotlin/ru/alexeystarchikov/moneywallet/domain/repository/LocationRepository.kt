package ru.alexeystarchikov.moneywallet.domain.repository

import android.content.Context
import io.reactivex.rxjava3.core.Single
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver

interface LocationRepository {
    fun getAvailableObserver(context: Context, checkLastKnowLocation: Boolean = true): Single<LocationObserver?>
}
