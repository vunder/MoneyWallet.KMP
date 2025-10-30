package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.lifecycle.ViewModel
import ru.alexeystarchikov.moneywallet.domain.LocationObserver

class CurrentLocationViewModel(
    locationObserver: LocationObserver
) : ViewModel() {
    val locations = locationObserver.locations
}