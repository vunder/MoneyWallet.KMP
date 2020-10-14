package ru.alexeystarchikov.moneywallet.location

import android.content.Context
import io.reactivex.rxjava3.core.Single

interface LocationRepository {
    fun getAvailableObserver(context: Context, checkLastKnowLocation: Boolean = true): Single<LocationObserver?>
}
