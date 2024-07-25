package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import javax.inject.Inject

@HiltViewModel
class CurrentLocationViewModel @Inject constructor(
    locationObserver: LocationObserver
): ViewModel() {
    val locations = locationObserver.locations
}